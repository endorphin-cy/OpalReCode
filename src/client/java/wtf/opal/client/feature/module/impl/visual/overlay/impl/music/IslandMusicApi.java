package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class IslandMusicApi {
    private static final String NETEASE_BASE = "https://music.163.com";
    private static final String VKEYS_NETEASE_LYRIC_API = "https://api.vkeys.cn/v2/music/netease/lyric";

    private IslandMusicApi() {
    }

    public static IslandMusicTrack loadTrack(final String source, final String sourceAppId, final String title, final String artist, final long durationMs) throws Exception {
        String normalizedSource = normalizeSource(source, sourceAppId);
        if ("unknown".equals(normalizedSource)) {
            normalizedSource = detectRunningSource();
        }
        final IslandMusicTrack searched = switch (normalizedSource) {
            case "qqmusic" -> QQMusicApi.searchTrack(title, artist, durationMs);
            case "netease" -> searchTrack(title, artist, durationMs);
            default -> searchBestTrack(title, artist, durationMs);
        };
        final IslandMusicTrack track = searched != null ? searched : new IslandMusicTrack(title + "|" + artist);
        final String resolvedSource = normalizeResolvedSource(track.source, normalizedSource);
        track.source = resolvedSource;
        track.sourceAppId = sourceAppId == null ? "" : sourceAppId;
        track.playerName = switch (resolvedSource) {
            case "qqmusic" -> "QQMusic";
            case "netease" -> "NetEase Music";
            default -> "Player";
        };
        track.name = track.name == null || track.name.isBlank() ? (title == null ? "" : title) : track.name;
        track.author = track.author == null || track.author.isBlank() ? (artist == null ? "" : artist) : track.author;
        if (track.durationMs <= 0L) {
            track.durationMs = Math.max(0L, durationMs);
        }

        if ("qqmusic".equals(resolvedSource)) {
            final OptionalLocalLyrics localLyrics = loadLocalLyrics(track.name, track.author);
            if (localLyrics.found()) {
                track.lyrics = parseCachedLyrics(localLyrics.lyricsBytes(), localLyrics.suffix());
                track.translatedLyrics = parseCachedLyrics(localLyrics.translatedLyricsBytes(), localLyrics.suffix().replace("_qm", "_qmts"));
            }
        }

        if ("netease".equals(resolvedSource) && track.id != null && !track.id.isBlank()) {
            loadLyrics(track);
        } else if ("qqmusic".equals(resolvedSource) && track.id != null && !track.id.isBlank()) {
            if (track.lyrics == null || track.lyrics.getLines().isEmpty()) {
                QQMusicApi.loadLyrics(track);
            }
        } else if (track.lyrics == null || track.lyrics.getLines().isEmpty()) {
            if ("qqmusic".equals(track.source) && track.id != null && !track.id.isBlank()) {
                QQMusicApi.loadLyrics(track);
            } else if (track.id != null && !track.id.isBlank()) {
                loadLyrics(track);
            }
        }

        loadCover(track);
        if (track.lyrics == null || track.lyrics.getLines().isEmpty()) {
            track.lyrics = createFallbackLyrics("Lyrics unavailable");
        }
        return track;
    }

    private static IslandMusicTrack searchBestTrack(final String title, final String artist, final long durationMs) throws Exception {
        final IslandMusicTrack qqTrack = QQMusicApi.searchTrack(title, artist, durationMs);
        final IslandMusicTrack neteaseTrack = searchTrack(title, artist, durationMs);
        final int qqScore = scoreTrack(qqTrack, title, artist, durationMs);
        final int neteaseScore = scoreTrack(neteaseTrack, title, artist, durationMs);
        if (qqScore <= 0 && neteaseScore <= 0) {
            return qqTrack != null ? qqTrack : neteaseTrack;
        }
        return qqScore >= neteaseScore ? qqTrack : neteaseTrack;
    }

    private static OptionalLocalLyrics loadLocalLyrics(final String title, final String artist) {
        return QQMusicLocalLyrics.findLyrics(title, artist)
                .map(found -> new OptionalLocalLyrics(true, found.lyricsBytes(), found.translatedLyricsBytes(), found.suffix()))
                .orElseGet(() -> new OptionalLocalLyrics(false, new byte[0], new byte[0], ""));
    }

    private static Lyrics parseCachedLyrics(final byte[] bytes, final String suffix) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        if (suffix != null && suffix.endsWith(".qrc")) {
            final Lyrics lyrics = QQMusicApi.parseCachedQrc(bytes);
            return lyrics.getLines().isEmpty() ? null : lyrics;
        }
        final String text = decodeCachedText(bytes);
        if (text.isBlank()) {
            return null;
        }
        final Lyrics lyrics = parseLrc(text);
        return lyrics.getLines().isEmpty() ? null : lyrics;
    }

    private static String decodeCachedText(final byte[] bytes) {
        final String utf8 = new String(bytes, StandardCharsets.UTF_8);
        if (!utf8.contains("\u0000")) {
            return utf8;
        }
        return new String(bytes, StandardCharsets.UTF_16LE);
    }

    private static IslandMusicTrack searchTrack(final String title, final String artist, final long durationMs) throws Exception {
        final String query = ((title == null ? "" : title.trim()) + " " + (artist == null ? "" : artist.trim())).trim();
        final Map<String, String> params = new LinkedHashMap<>();
        params.put("s", query);
        params.put("type", "1");
        params.put("limit", "10");
        params.put("offset", "0");
        params.put("total", "true");
        final String response = IslandMusicHttp.post(NETEASE_BASE + "/api/cloudsearch/pc", params, null);
        final JsonObject root = JsonParser.parseString(response).getAsJsonObject();
        final JsonObject result = root.getAsJsonObject("result");
        if (result == null) {
            return null;
        }
        final JsonArray songs = result.getAsJsonArray("songs");
        if (songs == null || songs.isEmpty()) {
            return null;
        }
        final JsonObject best = chooseBest(songs, title, artist, durationMs);
        final String id = best.get("id").getAsString();
        final IslandMusicTrack track = new IslandMusicTrack(id);
        track.source = "netease";
        track.name = getString(best, "name", title);
        track.author = extractArtists(best.getAsJsonArray("ar"), artist);
        final JsonObject album = best.getAsJsonObject("al");
        if (album != null) {
            track.albumName = getString(album, "name", "");
            track.picUrl = getString(album, "picUrl", "");
        }
        if (best.has("dt") && !best.get("dt").isJsonNull()) {
            track.durationMs = best.get("dt").getAsLong();
        }
        return track;
    }

    private static JsonObject chooseBest(final JsonArray songs, final String title, final String artist, final long durationMs) {
        final String expectedTitle = normalize(title);
        final String expectedArtist = normalize(artist);
        JsonObject best = songs.get(0).getAsJsonObject();
        int bestScore = Integer.MIN_VALUE;

        for (final JsonElement element : songs) {
            final JsonObject candidate = element.getAsJsonObject();
            final String candidateTitle = normalize(getString(candidate, "name", ""));
            final String candidateArtist = normalize(extractArtists(candidate.getAsJsonArray("ar"), ""));
            final long candidateDuration = candidate.has("dt") && !candidate.get("dt").isJsonNull() ? candidate.get("dt").getAsLong() : 0L;

            int score = 0;
            if (candidateTitle.equals(expectedTitle)) {
                score += 120;
            } else if (candidateTitle.contains(expectedTitle) || expectedTitle.contains(candidateTitle)) {
                score += 80;
            }

            if (expectedArtist.isBlank()) {
                score += 15;
            } else if (candidateArtist.equals(expectedArtist)) {
                score += 90;
            } else if (candidateArtist.contains(expectedArtist) || expectedArtist.contains(candidateArtist)) {
                score += 60;
            }

            if (durationMs > 0L && candidateDuration > 0L) {
                final long delta = Math.abs(candidateDuration - durationMs);
                if (delta <= 1500L) {
                    score += 60;
                } else if (delta <= 4000L) {
                    score += 30;
                } else if (delta <= 8000L) {
                    score += 10;
                }
            }

            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    private static int scoreTrack(final IslandMusicTrack track, final String title, final String artist, final long durationMs) {
        if (track == null) {
            return Integer.MIN_VALUE;
        }
        final String expectedTitle = normalize(title);
        final String expectedArtist = normalize(artist);
        final String candidateTitle = normalize(track.name);
        final String candidateArtist = normalize(track.author);
        final long candidateDuration = track.durationMs;
        int score = 0;
        if (candidateTitle.equals(expectedTitle)) {
            score += 120;
        } else if (!candidateTitle.isBlank() && (candidateTitle.contains(expectedTitle) || expectedTitle.contains(candidateTitle))) {
            score += 80;
        }
        if (expectedArtist.isBlank()) {
            score += 15;
        } else if (candidateArtist.equals(expectedArtist)) {
            score += 90;
        } else if (!candidateArtist.isBlank() && (candidateArtist.contains(expectedArtist) || expectedArtist.contains(candidateArtist))) {
            score += 60;
        }
        if (durationMs > 0L && candidateDuration > 0L) {
            final long delta = Math.abs(candidateDuration - durationMs);
            if (delta <= 1500L) {
                score += 60;
            } else if (delta <= 4000L) {
                score += 30;
            } else if (delta <= 8000L) {
                score += 10;
            }
        }
        return score;
    }

    private static void loadLyrics(final IslandMusicTrack track) throws Exception {
        if (loadLyricsFromVKeys(track)) {
            return;
        }
        final String url = NETEASE_BASE + "/api/song/lyric?id=" + URLEncoder.encode(track.id, StandardCharsets.UTF_8) + "&lv=-1&kv=-1&tv=-1";
        final String response = IslandMusicHttp.get(url, null, "https://music.163.com/", "https://music.163.com");
        final JsonObject root = JsonParser.parseString(response).getAsJsonObject();

        final JsonObject lrc = root.getAsJsonObject("lrc");
        if (lrc != null && lrc.has("lyric")) {
            track.lyrics = parseLrc(lrc.get("lyric").getAsString());
        } else {
            final JsonObject yrc = root.getAsJsonObject("yrc");
            if (yrc != null && yrc.has("lyric")) {
                track.lyrics = parseYrc(yrc.get("lyric").getAsString());
            }
        }

        final JsonObject tlyric = root.getAsJsonObject("tlyric");
        if (tlyric != null && tlyric.has("lyric")) {
            track.translatedLyrics = parseLrc(tlyric.get("lyric").getAsString());
        }

        final JsonObject romanylyric = root.getAsJsonObject("romanylyric");
        if (romanylyric != null && romanylyric.has("lyric")) {
            track.romanizedLyrics = parseLrc(romanylyric.get("lyric").getAsString());
        }
    }

    private static boolean loadLyricsFromVKeys(final IslandMusicTrack track) {
        try {
            if (track == null || track.id == null || track.id.isBlank()) {
                return false;
            }
            final String response = IslandMusicHttp.get(
                    VKEYS_NETEASE_LYRIC_API + "?id=" + URLEncoder.encode(track.id, StandardCharsets.UTF_8),
                    null,
                    "https://doc.vkeys.cn/",
                    "https://doc.vkeys.cn"
            );
            final JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            if (!root.has("code") || root.get("code").getAsInt() != 200 || !root.has("data") || root.get("data").isJsonNull()) {
                return false;
            }

            final JsonObject data = root.getAsJsonObject("data");
            final Lyrics lyric = firstLyrics(data,
                    "yrc",
                    "lyric",
                    "lrc",
                    "lyricText",
                    "wordLyric",
                    "yrcLyric");
            final Lyrics translated = firstLyrics(data,
                    "tlyric",
                    "trans",
                    "transLyric",
                    "translatedLyric",
                    "translatedLyrics");
            final Lyrics romanized = firstLyrics(data,
                    "romanylyric",
                    "roma",
                    "romaLyric",
                    "romanizedLyric",
                    "romanizedLyrics");

            boolean loaded = false;
            if (lyric != null && !lyric.getLines().isEmpty()) {
                track.lyrics = lyric;
                loaded = true;
            }
            if (translated != null && !translated.getLines().isEmpty()) {
                track.translatedLyrics = translated;
            }
            if (romanized != null && !romanized.getLines().isEmpty()) {
                track.romanizedLyrics = romanized;
            }
            return loaded;
        } catch (final Exception ignored) {
            return false;
        }
    }

    private static void loadCover(final IslandMusicTrack track) throws Exception {
        if (track.picUrl == null || track.picUrl.isBlank()) {
            return;
        }
        final File coverFile = new File(MusicStateManager.getCoverDir(), sanitize(track.name) + "-" + sanitize(track.id) + ".png");
        if (!coverFile.exists()) {
            IslandMusicHttp.download(track.picUrl + (track.picUrl.contains("?") ? "&" : "?") + "param=256y256", coverFile.toPath());
        }
        track.coverFile = coverFile;
    }

    public static Lyrics parseLrc(final String text) {
        final Lyrics lyrics = new Lyrics();
        if (text == null || text.isBlank()) {
            return lyrics;
        }
        final String normalized = text.replace("\r\n", "\n");
        for (final String rawLine : normalized.split("\n")) {
            if (!rawLine.startsWith("[") || !rawLine.contains("]")) {
                continue;
            }
            final int end = rawLine.indexOf(']');
            final String timeText = rawLine.substring(1, end);
            if (!timeText.contains(":")) {
                continue;
            }
            final String content = rawLine.substring(end + 1).trim();
            if (content.isBlank()) {
                continue;
            }
            final Lyrics.Line line = new Lyrics.Line();
            line.type = 1;
            line.timeTick = timeText;
            line.time = parseLrcTime(timeText);
            line.addWord(new Lyrics.Word(content, 0L, 0L));
            lyrics.addLine(line);
        }
        applyLineDurations(lyrics);
        return lyrics;
    }

    public static Lyrics parseYrc(final String text) {
        final Lyrics lyrics = new Lyrics();
        if (text == null || text.isBlank()) {
            return lyrics;
        }
        final String normalized = text.replace("\r\n", "\n");
        for (final String rawLine : normalized.split("\n")) {
            if (!rawLine.startsWith("[") || !rawLine.contains("]")) {
                continue;
            }
            final String[] split = rawLine.split("]", 2);
            final String[] head = split[0].substring(1).split(",");
            if (head.length < 2 || split.length < 2) {
                continue;
            }
            final Lyrics.Line line = new Lyrics.Line();
            line.time = parseLong(head[0]);
            line.duration = parseLong(head[1]);
            for (final String part : split[1].split("\\(")) {
                if (part.isBlank()) {
                    continue;
                }
                final String[] wordSplit = part.split("\\)", 2);
                if (wordSplit.length < 2) {
                    continue;
                }
                final String[] wordTime = wordSplit[0].split(",");
                if (wordTime.length < 2) {
                    continue;
                }
                line.addWord(new Lyrics.Word(wordSplit[1], parseLong(wordTime[0]), parseLong(wordTime[1])));
            }
            lyrics.addLine(line);
        }
        applyLineDurations(lyrics);
        return lyrics;
    }

    private static Lyrics firstLyrics(final JsonObject data, final String... keys) {
        if (data == null) {
            return null;
        }
        for (final String key : keys) {
            final Lyrics lyrics = parseLyricsText(getString(data, key, ""));
            if (lyrics != null && !lyrics.getLines().isEmpty()) {
                return lyrics;
            }
        }
        return null;
    }

    private static Lyrics parseLyricsText(final String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        final String normalized = text.replace("\\n", "\n").replace("\r\n", "\n").trim();
        if (normalized.isBlank()) {
            return null;
        }
        Lyrics lyrics;
        if (normalized.contains("](") || normalized.matches("(?s).*\\[\\d+,\\d+].*")) {
            lyrics = parseYrc(normalized);
            if (!lyrics.getLines().isEmpty()) {
                return lyrics;
            }
        }
        lyrics = parseLrc(normalized);
        return lyrics.getLines().isEmpty() ? null : lyrics;
    }

    private static void applyLineDurations(final Lyrics lyrics) {
        for (int i = 0; i < lyrics.getLines().size(); i++) {
            final Lyrics.Line line = lyrics.getLines().get(i);
            if (line.duration > 0L) {
                continue;
            }
            final long nextTime = i + 1 < lyrics.getLines().size() ? lyrics.getLines().get(i + 1).time : Long.MAX_VALUE;
            if (nextTime > line.time && nextTime < Long.MAX_VALUE) {
                line.duration = nextTime - line.time;
            }
        }
    }

    private static Lyrics createFallbackLyrics(final String text) {
        final Lyrics lyrics = new Lyrics();
        final Lyrics.Line line = new Lyrics.Line();
        line.time = 0L;
        line.duration = Long.MAX_VALUE;
        line.addWord(new Lyrics.Word(text, 0L, Long.MAX_VALUE));
        lyrics.addLine(line);
        return lyrics;
    }

    private static long parseLrcTime(final String timeText) {
        try {
            final String[] parts = timeText.split(":");
            final int minutes = Integer.parseInt(parts[0]);
            final float seconds = Float.parseFloat(parts[1]);
            return (long) (minutes * 60000L + seconds * 1000L);
        } catch (final Exception ignored) {
            return 0L;
        }
    }

    private static long parseLong(final String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (final Exception ignored) {
            return 0L;
        }
    }

    private static String extractArtists(final JsonArray artists, final String fallback) {
        if (artists == null || artists.isEmpty()) {
            return fallback == null ? "" : fallback;
        }
        final StringBuilder builder = new StringBuilder();
        for (final JsonElement element : artists) {
            final JsonObject artist = element.getAsJsonObject();
            if (!builder.isEmpty()) {
                builder.append(" / ");
            }
            builder.append(getString(artist, "name", ""));
        }
        return builder.toString();
    }

    private static String getString(final JsonObject object, final String key, final String fallback) {
        return object != null && object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : fallback;
    }

    private static String normalizeSource(final String source, final String sourceAppId) {
        final String combined = ((source == null ? "" : source) + " " + (sourceAppId == null ? "" : sourceAppId)).toLowerCase();
        if (combined.contains("qqmusic")) {
            return "qqmusic";
        }
        if (combined.contains("cloudmusic") || combined.contains("netease") || combined.contains("163")) {
            return "netease";
        }
        return "unknown";
    }

    private static String normalizeResolvedSource(final String searchedSource, final String fallbackSource) {
        final String normalizedSearched = normalizeSource(searchedSource, "");
        return "unknown".equals(normalizedSearched) ? fallbackSource : normalizedSearched;
    }

    private static String normalize(final String text) {
        return text == null ? "" : text.trim().toLowerCase().replace(" ", "");
    }

    private static String detectRunningSource() {
        final boolean qqRunning = isProcessRunning("qqmusic");
        final boolean neteaseRunning = isProcessRunning("cloudmusic");
        if (qqRunning && !neteaseRunning) {
            return "qqmusic";
        }
        if (neteaseRunning && !qqRunning) {
            return "netease";
        }
        return "unknown";
    }

    private static boolean isProcessRunning(final String keyword) {
        try {
            return ProcessHandle.allProcesses()
                    .map(ProcessHandle::info)
                    .map(ProcessHandle.Info::command)
                    .flatMap(java.util.Optional::stream)
                    .map(String::toLowerCase)
                    .anyMatch(command -> command.contains(keyword));
        } catch (final Exception ignored) {
            return false;
        }
    }

    private static String sanitize(final String text) {
        return text == null || text.isBlank() ? "track" : text.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private record OptionalLocalLyrics(boolean found, byte[] lyricsBytes, byte[] translatedLyricsBytes, String suffix) {
    }
}
