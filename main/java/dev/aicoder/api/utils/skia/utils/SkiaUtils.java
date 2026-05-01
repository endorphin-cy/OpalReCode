package dev.aicoder.api.utils.skia.utils;

import io.github.humbleui.skija.Data;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

public class SkiaUtils {
    public static Optional<byte[]> convertToBytes(String path) {
        try (InputStream inputStream = getResourceAsStream(path)) {
            if (inputStream == null) {
                return Optional.empty();
            }
            return Optional.of(inputStream.readAllBytes());
        } catch (IOException exception) {
            return Optional.empty();
        }
    }

    public static Optional<Data> convertToData(String path) {
        return convertToBytes(path).map(Data::makeFromBytes);
    }

    public static InputStream getResourceAsStream(String path) {
        return SkiaUtils.class.getResourceAsStream(path);
    }
}
