package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import dsj.smtc.SmtcLoader;
import net.minecraft.client.MinecraftClient;

import java.io.File;
import java.nio.file.Files;
import java.util.Base64;

public final class SmtcMediaBridge {
    private SmtcMediaBridge() {
    }

    public static Snapshot readSnapshot() {
        try {
            final String info = SmtcLoader.getSmtcInfo();
            if (info == null || info.isBlank()) {
                return Snapshot.notFound("SMTC empty");
            }

            final String[] parts = info.split("\\|", -1);
            if (parts.length < 4 || "No media".equalsIgnoreCase(parts[0]) || "No Media".equalsIgnoreCase(parts[0])) {
                return Snapshot.notFound("No media");
            }

            final TitleArtist meta = splitTitle(parts[0]);
            final long currentTimeMs = parseSeconds(parts[1]);
            final long totalTimeMs = parseSeconds(parts[2]);
            final String coverBase64 = parts[3] == null ? "" : parts[3].trim();
            final boolean active = currentTimeMs > 0L || totalTimeMs > 0L;

            return new Snapshot(
                    true,
                    meta.title(),
                    meta.artist(),
                    "",
                    currentTimeMs,
                    totalTimeMs,
                    active,
                    coverBase64,
                    info,
                    ""
            );
        } catch (final Throwable throwable) {
            return Snapshot.notFound(throwable.getClass().getSimpleName());
        }
    }

    public static File decodeCover(final String key, final String coverBase64) {
        if (coverBase64 == null || coverBase64.isBlank() || "No Media".equalsIgnoreCase(coverBase64)) {
            return null;
        }
        try {
            String payload = coverBase64.trim();
            final int dataIndex = payload.indexOf("base64,");
            if (dataIndex >= 0) {
                payload = payload.substring(dataIndex + "base64,".length());
            }
            final byte[] bytes = Base64.getDecoder().decode(payload);
            if (bytes.length == 0) {
                return null;
            }

            final String extension = detectExtension(bytes);
            final File target = new File(getCoverDirectory(), sanitize(key) + extension);
            if (!target.exists() || Files.size(target.toPath()) != bytes.length) {
                Files.write(target.toPath(), bytes);
            }
            return target.exists() ? target : null;
        } catch (final Exception ignored) {
            return null;
        }
    }

    private static long parseSeconds(final String value) {
        try {
            return (long) (Double.parseDouble(value.trim()) * 1000.0d);
        } catch (final Exception ignored) {
            return 0L;
        }
    }

    private static TitleArtist splitTitle(final String rawTitle) {
        final String normalized = rawTitle == null ? "" : rawTitle.trim();
        if (normalized.contains(" - ")) {
            final String[] split = normalized.split("\\s+-\\s+", 2);
            return new TitleArtist(split[0].trim(), split[1].trim());
        }
        return new TitleArtist(normalized, "");
    }

    private static String detectExtension(final byte[] bytes) {
        if (bytes.length >= 8
                && bytes[0] == (byte) 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47) {
            return ".png";
        }
        if (bytes.length >= 3
                && bytes[0] == (byte) 0xFF
                && bytes[1] == (byte) 0xD8
                && bytes[2] == (byte) 0xFF) {
            return ".jpg";
        }
        if (bytes.length >= 4
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F') {
            return ".webp";
        }
        return ".img";
    }

    private static File getCoverDirectory() {
        final File root = new File(MinecraftClient.getInstance().runDirectory, "Endorphins/qqmusic/cover");
        if (!root.exists()) {
            root.mkdirs();
        }
        return root;
    }

    private static String sanitize(final String text) {
        return text == null || text.isBlank() ? "track" : text.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    public record Snapshot(
            boolean found,
            String title,
            String artist,
            String album,
            long currentTimeMs,
            long totalTimeMs,
            boolean playing,
            String coverBase64,
            String rawInfo,
            String error
    ) {
        public static Snapshot notFound(final String error) {
            return new Snapshot(false, "", "", "", 0L, 0L, false, "", "", error == null ? "" : error);
        }
    }

    private record TitleArtist(String title, String artist) {
    }
}
