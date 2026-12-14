package com.psr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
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
