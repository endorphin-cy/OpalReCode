package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public final class QQMusicLocalLyrics {
    private QQMusicLocalLyrics() {
    }

    public static Optional<LocalLyrics> findLyrics(final String title, final String artist) {
        final Path cacheDir = detectCacheDir();
        if (cacheDir == null) {
            return Optional.empty();
        }
        final CachedFile mainFile = findBest(cacheDir, title, artist, "_qm.qrc", "_qm.lrc");
        if (mainFile == null) {
            return Optional.empty();
        }
        final byte[] main = readBytes(mainFile.path());
        if (main.length == 0) {
            return Optional.empty();
        }

        byte[] translated = new byte[0];
        final Path translatedPath = resolveSiblingVariant(mainFile.path(), mainFile.suffix(), mainFile.suffix().replace("_qm", "_qmts"));
        if (translatedPath != null && Files.exists(translatedPath)) {
            translated = readBytes(translatedPath);
        }
        return Optional.of(new LocalLyrics(main, translated, mainFile.suffix()));
    }

    private static Path detectCacheDir() {
        final String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) {
            final Path ini = Paths.get(appData, "Tencent", "QQMusic", "WebkitCachePath.ini");
            if (Files.exists(ini)) {
                try {
                    for (final String line : Files.readAllLines(ini, StandardCharsets.UTF_8)) {
                        final String trimmed = line.trim();
                        if (trimmed.startsWith("Path=")) {
                            final Path webkit = Paths.get(trimmed.substring("Path=".length()));
                            final Path parent = webkit.getParent();
                            if (parent != null) {
                                final Path lyricDir = parent.resolve("QQMusicLyricNew");
                                if (Files.isDirectory(lyricDir)) {
                                    return lyricDir;
                                }
                            }
                        }
                    }
                } catch (final IOException ignored) {
                }
            }
        }

        for (char drive = 'C'; drive <= 'Z'; drive++) {
            final Path lyricDir = Paths.get(drive + ":\\QQMusicCache\\QQMusicLyricNew");
            if (Files.isDirectory(lyricDir)) {
                return lyricDir;
            }
        }
        return null;
    }

    private static CachedFile findBest(final Path cacheDir, final String title, final String artist, final String... suffixes) {
        final String normalizedTitle = normalize(title);
        final String normalizedArtist = normalize(artist);
        try (Stream<Path> stream = Files.list(cacheDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> scoreCandidate(path, normalizedTitle, normalizedArtist, suffixes))
                    .filter(scored -> scored != null)
                    .filter(scored -> scored.score > 0)
                    .max(Comparator.comparingInt(scored -> scored.score))
                    .map(scored -> new CachedFile(scored.path, scored.suffix))
                    .orElse(null);
        } catch (final IOException ignored) {
            return null;
        }
    }

    private static ScoredPath scoreCandidate(final Path path, final String title, final String artist, final String... suffixes) {
        final String name = path.getFileName().toString();
        for (final String suffix : suffixes) {
            if (!name.endsWith(suffix)) {
                continue;
            }
            return new ScoredPath(path, suffix, score(name, title, artist, suffix));
        }
        return null;
    }

    private static int score(final String fileName, final String title, final String artist, final String suffix) {
        final String base = fileName.substring(0, fileName.length() - suffix.length());
        final String[] parts = base.split(" - ", 4);
        if (parts.length < 2) {
            return 0;
        }
        final String fileArtist = normalize(parts[0]);
        final String fileTitle = normalize(parts[1]);
        int score = 0;
        if (fileTitle.equals(title)) {
            score += 100;
        } else if (fileTitle.contains(title) || title.contains(fileTitle)) {
            score += 60;
        } else {
            return 0;
        }
        if (artist.isBlank()) {
            return score;
        }
        if (fileArtist.equals(artist)) {
            score += 50;
        } else if (fileArtist.contains(artist) || artist.contains(fileArtist)) {
            score += 30;
        }
        return score;
    }

    private static Path resolveSiblingVariant(final Path path, final String oldSuffix, final String newSuffix) {
        final String fileName = path.getFileName().toString();
        if (!fileName.endsWith(oldSuffix)) {
            return null;
        }
        return path.resolveSibling(fileName.substring(0, fileName.length() - oldSuffix.length()) + newSuffix);
    }

    private static byte[] readBytes(final Path path) {
        try {
            return Files.readAllBytes(path);
        } catch (final IOException ignored) {
            return new byte[0];
        }
    }

    private static String normalize(final String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT)
                .replace('_', ' ')
                .replace('/', ' ')
                .replace('\\', ' ')
                .trim();
    }

    public record LocalLyrics(byte[] lyricsBytes, byte[] translatedLyricsBytes, String suffix) {
    }

    private record CachedFile(Path path, String suffix) {
    }

    private record ScoredPath(Path path, String suffix, int score) {
    }
}
