package dev.aicoder.api.utils.skia.image;

import io.github.humbleui.skija.Image;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public class ImageHelper {
    private final Map<String, Image> images = new HashMap<>();
    private final Map<Integer, Image> textures = new HashMap<>();

    public boolean load(int texture, float width, float height, Object origin) {
        return textures.containsKey(texture);
    }

    public boolean load(File file) {
        if (file == null || !file.exists()) {
            return false;
        }
        String key = file.getAbsolutePath();
        if (images.containsKey(key)) {
            return true;
        }
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            Image image = Image.makeDeferredFromEncodedBytes(bytes);
            if (image == null) {
                return false;
            }
            images.put(key, image);
            return true;
        } catch (IOException exception) {
            return false;
        }
    }

    public boolean loadResource(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        if (images.containsKey(path)) {
            return true;
        }
        try (InputStream inputStream = ImageHelper.class.getClassLoader().getResourceAsStream(path)) {
            if (inputStream == null) {
                return false;
            }
            byte[] bytes = inputStream.readAllBytes();
            Image image = Image.makeDeferredFromEncodedBytes(bytes);
            if (image == null) {
                return false;
            }
            images.put(path, image);
            return true;
        } catch (IOException exception) {
            return false;
        }
    }

    public Image get(String key) {
        return images.get(key);
    }

    public Image get(int texture) {
        return textures.get(texture);
    }

    public int getWidth(String key) {
        Image image = images.get(key);
        return image != null ? image.getWidth() : 0;
    }

    public int getHeight(String key) {
        Image image = images.get(key);
        return image != null ? image.getHeight() : 0;
    }
}
