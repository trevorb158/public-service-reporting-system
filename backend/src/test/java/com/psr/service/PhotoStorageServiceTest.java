package com.psr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class PhotoStorageServiceTest {
    @TempDir Path tempDirectory;

    @Test
    void savesAndReadsReencodedPngUsingGeneratedKey() throws Exception {
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "png", encoded);
        PhotoStorageService storage = new PhotoStorageService(tempDirectory.toString());

        var saved = storage.save(new MockMultipartFile("photo", "user-name.png", "image/png", encoded.toByteArray()));
        var read = storage.read(saved.storageKey());

        assertThat(saved.storageKey()).matches("[0-9a-f-]{36}\\.png");
        assertThat(saved.contentType()).isEqualTo("image/png");
        assertThat(read.bytes()).startsWith((byte) 0x89, (byte) 0x50, (byte) 0x4e, (byte) 0x47);
        try (var files = Files.list(tempDirectory)) { assertThat(files.count()).isEqualTo(1); }
    }

    @Test
    void readsGpsWithoutSavingThePhoto() throws Exception {
        PhotoStorageService storage = new PhotoStorageService(tempDirectory.toString());
        var result = storage.readLocation(new MockMultipartFile("photo", "gps.jpg", "image/jpeg", jpegWithGps()));
        assertThat(result.latitude()).isEqualByComparingTo("-6.50000000");
        assertThat(result.longitude()).isEqualByComparingTo("39.25000000");
        try (var files = Files.list(tempDirectory)) { assertThat(files.count()).isZero(); }
    }

    @Test
    void photoWithoutGpsReturnsNoLocation() throws Exception {
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "png", encoded);
        var result = new PhotoStorageService(tempDirectory.toString())
            .readLocation(new MockMultipartFile("photo", "plain.png", "image/png", encoded.toByteArray()));
        assertThat(result.latitude()).isNull();
        assertThat(result.longitude()).isNull();
    }

    @Test
    void rejectsInvalidImageForLocationReading() {
        var storage = new PhotoStorageService(tempDirectory.toString());
        assertThatThrownBy(() -> storage.readLocation(new MockMultipartFile("photo", "x.jpg", "image/jpeg", new byte[] {1, 2, 3})))
            .isInstanceOf(PhotoStorageService.PhotoException.class);
    }

    private byte[] jpegWithGps() throws Exception {
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "jpeg", jpeg);
        ByteBuffer tiff = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN);
        tiff.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(8);
        tiff.putShort((short) 1);
        entry(tiff, 0x8825, 4, 1, 26);
        tiff.putInt(0).putShort((short) 4);
        entry(tiff, 1, 2, 2, 'S');
        entry(tiff, 2, 5, 3, 80);
        entry(tiff, 3, 2, 2, 'E');
        entry(tiff, 4, 5, 3, 104);
        tiff.putInt(0);
        for (int n : new int[] {6, 30, 0, 39, 15, 0}) tiff.putInt(n).putInt(1);
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        byte[] image = jpeg.toByteArray();
        result.write(image, 0, 2);
        result.write(new byte[] {(byte) 0xff, (byte) 0xe1, 0, (byte) 136, 'E', 'x', 'i', 'f', 0, 0});
        result.write(tiff.array());
        result.write(image, 2, image.length - 2);
        return result.toByteArray();
    }

    private void entry(ByteBuffer buffer, int tag, int type, int count, int value) {
        buffer.putShort((short) tag).putShort((short) type).putInt(count).putInt(value);
    }

    @Test
    void acceptsPhotoLargerThanOldLimitAndRejectsOverNewLimit() throws Exception {
        var storage = new PhotoStorageService(tempDirectory.toString());
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB), "jpeg", encoded);
        byte[] largerPhoto = java.util.Arrays.copyOf(encoded.toByteArray(), 6 * 1024 * 1024);
        var saved = storage.save(new MockMultipartFile("photo", "large.jpg", "image/jpeg", largerPhoto));
        assertThat(saved.contentType()).isEqualTo("image/jpeg");
        assertThatThrownBy(() -> storage.save(new MockMultipartFile(
            "photo", "too-large.jpg", "image/jpeg", new byte[10 * 1024 * 1024 + 1])))
            .isInstanceOf(PhotoStorageService.PhotoException.class)
            .satisfies(error -> assertThat(((PhotoStorageService.PhotoException) error).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void rejectsUnsupportedDeclaredMediaType() {
        PhotoStorageService storage = new PhotoStorageService(tempDirectory.toString());
        assertThatThrownBy(() -> storage.save(new MockMultipartFile("photo", "x.gif", "image/gif", new byte[] {1})))
            .isInstanceOf(PhotoStorageService.PhotoException.class)
            .satisfies(error -> assertThat(((PhotoStorageService.PhotoException) error).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void rejectsNonImageBytesEvenWhenTypeClaimsPng() {
        PhotoStorageService storage = new PhotoStorageService(tempDirectory.toString());
        assertThatThrownBy(() -> storage.save(new MockMultipartFile("photo", "x.png", "image/png", new byte[] {1, 2, 3})))
            .isInstanceOf(PhotoStorageService.PhotoException.class);
    }
}
