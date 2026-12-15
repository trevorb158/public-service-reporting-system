package com.psr.service;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.GpsDirectory;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Stores only decoded/re-encoded pixels, never the uploaded file or its embedded metadata. */
@Service
public class PhotoStorageService {
    public static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final long MAX_PIXELS = 20_000_000L;
    private final Path root;

    public PhotoStorageService(@Value("${psr.photos.storage-dir:${user.home}/.local/share/public-service-reporting-system/photos}") String storageDir) {
        this.root = Path.of(storageDir).toAbsolutePath().normalize();
    }

    public StoredPhoto save(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) throw invalid("Choose a JPEG or PNG image.");
        if (upload.getSize() > MAX_BYTES) throw invalid("The image must be no larger than 10 MiB.");
        String declared = upload.getContentType();
        if (!"image/jpeg".equalsIgnoreCase(declared) && !"image/png".equalsIgnoreCase(declared)) {
            throw invalid("Only JPEG and PNG images are supported.");
        }
        try {
            byte[] input = upload.getBytes();
            BufferedImage decoded = decode(input, declared);
            int orientation = readOrientation(input);
            BufferedImage corrected = orient(decoded, orientation);
            String extension = "image/png".equalsIgnoreCase(declared) ? "png" : "jpg";
            byte[] clean = encode(corrected, extension);
            if (clean.length > MAX_BYTES) throw invalid("The processed image exceeds the 10 MiB limit.");

            Files.createDirectories(root);
            try { Files.setPosixFilePermissions(root, PosixFilePermissions.fromString("rwx------")); }
            catch (UnsupportedOperationException ignored) { /* Non-POSIX filesystems use their platform defaults. */ }
            // Never trust a client filename; only this generated key is persisted with the report.
            String key = UUID.randomUUID() + "." + extension;
            Path destination = safePath(key);
            Path temporary = Files.createTempFile(root, ".psr-photo-", ".tmp");
            try {
                Files.write(temporary, clean);
                try { Files.setPosixFilePermissions(temporary, PosixFilePermissions.fromString("rw-------")); }
                catch (UnsupportedOperationException ignored) { /* Best effort on platforms with POSIX permissions. */ }
                try {
                    Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(temporary, destination);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            return new StoredPhoto(key, "image/" + (extension.equals("jpg") ? "jpeg" : "png"));
        } catch (PhotoException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new PhotoException(HttpStatus.INTERNAL_SERVER_ERROR, "The image could not be processed or saved.", exception);
        }
    }

    /** Reads only GPS coordinates on explicit request. The upload is never stored. */
    public PhotoLocation readLocation(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) throw invalid("Choose a JPEG or PNG image.");
        if (upload.getSize() > MAX_BYTES) throw invalid("The image must be no larger than 10 MiB.");
        String declared = upload.getContentType();
        if (!"image/jpeg".equalsIgnoreCase(declared) && !"image/png".equalsIgnoreCase(declared)) {
            throw invalid("Only JPEG and PNG images are supported.");
        }
        try {
            byte[] input = upload.getBytes();
            // Validate the actual format and dimensions before parsing metadata.
            decode(input, declared);
            Metadata metadata = ImageMetadataReader.readMetadata(new ByteArrayInputStream(input));
            GpsDirectory gps = metadata.getFirstDirectoryOfType(GpsDirectory.class);
            var location = gps == null ? null : gps.getGeoLocation();
            if (location == null || !Double.isFinite(location.getLatitude())
                    || !Double.isFinite(location.getLongitude())
                    || Math.abs(location.getLatitude()) > 90 || Math.abs(location.getLongitude()) > 180) {
                return new PhotoLocation(null, null);
            }
            return new PhotoLocation(coordinate(location.getLatitude()), coordinate(location.getLongitude()));
        } catch (PhotoException exception) {
            throw exception;
        } catch (Exception exception) {
            throw invalid("The photo location could not be read.");
        }
    }

    private BigDecimal coordinate(double value) {
        return BigDecimal.valueOf(value).setScale(8, RoundingMode.HALF_UP);
    }

    public record PhotoLocation(BigDecimal latitude, BigDecimal longitude) { }

    public PhotoContent read(String key) {
        Path path = safePath(key);
        try {
            byte[] bytes = Files.readAllBytes(path);
            String type = key.endsWith(".png") ? "image/png" : "image/jpeg";
            return new PhotoContent(bytes, type);
        } catch (IOException exception) {
            throw new PhotoException(HttpStatus.NOT_FOUND, "Photo not found.", exception);
        }
    }

    public void delete(String key) {
        try { Files.deleteIfExists(safePath(key)); }
        catch (IOException ignored) { /* A failed cleanup is safer than masking the database error. */ }
    }

    private Path safePath(String key) {
        if (key == null || !key.matches("[0-9a-f-]{36}\\.(jpg|png)")) {
            throw new PhotoException(HttpStatus.NOT_FOUND, "Photo not found.");
        }
        Path path = root.resolve(key).normalize();
        if (!path.getParent().equals(root)) throw new PhotoException(HttpStatus.NOT_FOUND, "Photo not found.");
        return path;
    }

    private BufferedImage decode(byte[] bytes, String declaredType) throws IOException {
        try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (stream == null) throw invalid("The uploaded file is not a valid image.");
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalid("The uploaded file is not a valid image.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                boolean matches = (declaredType.equalsIgnoreCase("image/jpeg") && (format.equals("jpeg") || format.equals("jpg")))
                    || (declaredType.equalsIgnoreCase("image/png") && format.equals("png"));
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (!matches || width < 1 || height < 1 || (long) width * height > MAX_PIXELS) {
                    throw invalid("The image format or dimensions are not supported.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) throw invalid("The uploaded file is not a valid image.");
                return image;
            } finally { reader.dispose(); }
        }
    }

    private int readOrientation(byte[] bytes) {
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(new ByteArrayInputStream(bytes));
            ExifIFD0Directory directory = metadata.getFirstDirectoryOfType(ExifIFD0Directory.class);
            return directory == null ? 1 : directory.getInt(ExifIFD0Directory.TAG_ORIENTATION);
        } catch (Exception ignored) {
            return 1;
        }
    }

    private BufferedImage orient(BufferedImage image, int orientation) {
        int width = image.getWidth(), height = image.getHeight();
        boolean swap = orientation >= 5 && orientation <= 8;
        int outWidth = swap ? height : width, outHeight = swap ? width : height;
        // EXIF values 2–8 are mirror/rotation transforms; bake them into pixels before metadata is discarded.
        AffineTransform transform = switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, width, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, width, height);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, height);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, height, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, height, width);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, width);
            default -> new AffineTransform();
        };
        int type = image.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage result = new BufferedImage(outWidth, outHeight, type);
        Graphics2D graphics = result.createGraphics();
        try { graphics.drawImage(image, transform, null); }
        finally { graphics.dispose(); }
        return result;
    }

    private byte[] encode(BufferedImage image, String format) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        if (!ImageIO.write(image, format.equals("jpg") ? "jpeg" : format, output)) {
            throw invalid("The image could not be re-encoded safely.");
        }
        return output.toByteArray();
    }

    private PhotoException invalid(String message) { return new PhotoException(HttpStatus.BAD_REQUEST, message); }

    public record StoredPhoto(String storageKey, String contentType) { }
    public record PhotoContent(byte[] bytes, String contentType) { }

    public static class PhotoException extends RuntimeException {
        private final HttpStatus status;
        public PhotoException(HttpStatus status, String message) { super(message); this.status = status; }
        public PhotoException(HttpStatus status, String message, Throwable cause) { super(message, cause); this.status = status; }
        public HttpStatus getStatus() { return status; }
    }
}
