package com.mdshahriar.outfit;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** Keeps photos in a folder, under names the app makes up itself. */
@Component
class PhotoStore {

    private final Path folder;

    PhotoStore(@Value("${outfit.photos}") Path folder) throws IOException {
        this.folder = Files.createDirectories(folder.toAbsolutePath());
    }

    Path folder() {
        return folder;
    }

    /** Returns the new file name, or null when no photo was sent. */
    String save(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) return null;
        try {
            String name = UUID.randomUUID() + "." + extension(photo);
            try (InputStream in = photo.getInputStream()) {
                Files.copy(in, folder.resolve(name));
            }
            return name;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void delete(String name) {
        if (name == null) return;
        try {
            Files.deleteIfExists(folder.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Looks inside the file, because its name and type can say anything. */
    private static String extension(MultipartFile photo) throws IOException {
        try (InputStream in = photo.getInputStream(); ImageInputStream image = ImageIO.createImageInputStream(in)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(image);
            if (readers.hasNext()) {
                String format = readers.next().getFormatName();
                if (format.equalsIgnoreCase("jpeg")) return "jpg";
                if (format.equalsIgnoreCase("png")) return "png";
            }
        }
        throw new BadRequestException("That file isn't a photo the app can use. Choose a JPEG or PNG.");
    }
}
