package dev.aicoder.mod.modules.impl.client.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicoder.mod.modules.impl.client.IslandMusic;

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

    public static IslandMusicTrack loadTrack(String source, String sourceAppId, String title, String artist, long durationMs) throws Exception {
        String normalizedSource = normalizeSource(source, sourceAppId);
        if ("unknown".equals(normalizedSource)) {
            normalizedSource = detectRunningSource();
        }
        IslandMusicTrack searched = switch (normalizedSource) {
            case "qqmusic" -> QQMusicApi.searchTrack(title, artist, durationMs);
            case "netease" -> searchTrack(title, artist, durationMs);
            default -> searchBestTrack(title, artist, durationMs);
        };
        IslandMusicTrack track = searched != null ? searched : new IslandMusicTrack(title + "|" + artist);
        String resolvedSource = normalizeResolvedSource(track.source, normalizedSource);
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
            OptionalLocalLyrics localLyrics = loadLocalLyrics(track.name, track.author);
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

    private static IslandMusicTrack searchBestTrack(String title, String artist, long durationMs) throws Exception {
        IslandMusicTrack qqTrack = QQMusicApi.searchTrack(title, artist, durationMs);
        IslandMusicTrack neteaseTrack = searchTrack(title, artist, durationMs);
        int qqScore = scoreTrack(qqTrack, title, artist, durationMs);
        int neteaseScore = scoreTrack(neteaseTrack, title, artist, durationMs);
        if (qqScore <= 0 && neteaseScore <= 0) {
            return qqTrack != null ? qqTrack : neteaseTrack;
        }
        return qqScore >= neteaseScore ? qqTrack : neteaseTrack;
    }

    private static OptionalLocalLyrics loadLocalLyrics(String title, String artist) {
        return QQMusicLocalLyrics.findLyrics(title, artist)
                .map(found -> new OptionalLocalLyrics(true, found.lyricsBytes(), found.translatedLyricsBytes(), found.suffix()))
                .orElseGet(() -> new OptionalLocalLyrics(false, new byte[0], new byte[0], ""));
    }

    private static Lyrics parseCachedLyrics(byte[] bytes, String suffix) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        if (suffix != null && suffix.endsWith(".qrc")) {
            Lyrics lyrics = QQMusicApi.parseCachedQrc(bytes);
            return lyrics.getLines().isEmpty() ? null : lyrics;
        }
        String text = decodeCachedText(bytes);
        if (text.isBlank()) {
            return null;
        }
        Lyrics lyrics = parseLrc(text);
        return lyrics.getLines().isEmpty() ? null : lyrics;
    }

    private static String decodeCachedText(byte[] bytes) {
        String utf8 = new String(bytes, StandardCharsets.UTF_8);
        if (!utf8.contains("\u0000")) {
            return utf8;
        }
        return new String(bytes, StandardCharsets.UTF_16LE);
    }

    private static IslandMusicTrack searchTrack(String title, String artist, long durationMs) throws Exception {
        String query = ((title == null ? "" : title.trim()) + " " + (artist == null ? "" : artist.trim())).trim();
        Map<String, String> params = new LinkedHashMap<>();
        params.put("s", query);
        params.put("type", "1");
        params.put("limit", "10");
        params.put("offset", "0");
        params.put("total", "true");
        String response = IslandMusicHttp.post(NETEASE_BASE + "/api/cloudsearch/pc", params, null);
        JsonObject root = JsonParser.parseString(response).getAsJsonObject();
        JsonObject result = root.getAsJsonObject("result");
        if (result == null) {
            return null;
        }
        JsonArray songs = result.getAsJsonArray("songs");
        if (songs == null || songs.isEmpty()) {
            return null;
        }
        JsonObject best = chooseBest(songs, title, artist, durationMs);
        String id = best.get("id").getAsString();
        IslandMusicTrack track = new IslandMusicTrack(id);
        track.source = "netease";
        track.name = getString(best, "name", title);
        track.author = extractArtists(best.getAsJsonArray("ar"), artist);
        JsonObject album = best.getAsJsonObject("al");
        if (album != null) {
            track.albumName = getString(album, "name", "");
            track.picUrl = getString(album, "picUrl", "");
        }
        if (best.has("dt") && !best.get("dt").isJsonNull()) {
            track.durationMs = best.get("dt").getAsLong();
        }
        return track;
    }

    private static JsonObject chooseBest(JsonArray songs, String title, String artist, long durationMs) {
        String expectedTitle = normalize(title);
        String expectedArtist = normalize(artist);
        JsonObject best = songs.get(0).getAsJsonObject();
        int bestScore = Integer.MIN_VALUE;

        for (JsonElement element : songs) {
            JsonObject candidate = element.getAsJsonObject();
            String candidateTitle = normalize(getString(candidate, "name", ""));
            String candidateArtist = normalize(extractArtists(candidate.getAsJsonArray("ar"), ""));
            long candidateDuration = candidate.has("dt") && !candidate.get("dt").isJsonNull() ? candidate.get("dt").getAsLong() : 0L;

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
                long delta = Math.abs(candidateDuration - durationMs);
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

    private static int scoreTrack(IslandMusicTrack track, String title, String artist, long durationMs) {
        if (track == null) {
            return Integer.MIN_VALUE;
        }
        String expectedTitle = normalize(title);
        String expectedArtist = normalize(artist);
        String candidateTitle = normalize(track.name);
        String candidateArtist = normalize(track.author);
        long candidateDuration = track.durationMs;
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
            long delta = Math.abs(candidateDuration - durationMs);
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

    private static void loadLyrics(IslandMusicTrack track) throws Exception {
        if (loadLyricsFromVKeys(track)) {
            return;
        }
        String url = NETEASE_BASE + "/api/song/lyric?id=" + URLEncoder.encode(track.id, StandardCharsets.UTF_8) + "&lv=-1&kv=-1&tv=-1";
        String response = IslandMusicHttp.get(url, null, "https://music.163.com/", "https://music.163.com");
        JsonObject root = JsonParser.parseString(response).getAsJsonObject();

        JsonObject lrc = root.getAsJsonObject("lrc");
        if (lrc != null && lrc.has("lyric")) {
            track.lyrics = parseLrc(lrc.get("lyric").getAsString());
        } else {
            JsonObject yrc = root.getAsJsonObject("yrc");
            if (yrc != null && yrc.has("lyric")) {
                track.lyrics = parseYrc(yrc.get("lyric").getAsString());
            }
        }

        JsonObject tlyric = root.getAsJsonObject("tlyric");
        if (tlyric != null && tlyric.has("lyric")) {
            track.translatedLyrics = parseLrc(tlyric.get("lyric").getAsString());
        }

        JsonObject romanylyric = root.getAsJsonObject("romanylyric");
        if (romanylyric != null && romanylyric.has("lyric")) {
            track.romanizedLyrics = parseLrc(romanylyric.get("lyric").getAsString());
        }
    }

    private static boolean loadLyricsFromVKeys(IslandMusicTrack track) {
        try {
            if (track == null || track.id == null || track.id.isBlank()) {
                return false;
            }
            String response = IslandMusicHttp.get(
                    VKEYS_NETEASE_LYRIC_API + "?id=" + URLEncoder.encode(track.id, StandardCharsets.UTF_8),
                    null,
                    "https://doc.vkeys.cn/",
                    "https://doc.vkeys.cn"
            );
            JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            if (!root.has("code") || root.get("code").getAsInt() != 200 || !root.has("data") || root.get("data").isJsonNull()) {
                return false;
            }

            JsonObject data = root.getAsJsonObject("data");
            Lyrics lyric = firstLyrics(data,
                    "yrc",
                    "lyric",
                    "lrc",
                    "lyricText",
                    "wordLyric",
                    "yrcLyric");
            Lyrics translated = firstLyrics(data,
                    "tlyric",
                    "trans",
                    "transLyric",
                    "translatedLyric",
                    "translatedLyrics");
            Lyrics romanized = firstLyrics(data,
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
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void loadCover(IslandMusicTrack track) throws Exception {
        if (track.picUrl == null || track.picUrl.isBlank()) {
            return;
        }
        File coverFile = new File(IslandMusic.getCoverDir(), sanitize(track.name) + "-" + sanitize(track.id) + ".png");
        if (!coverFile.exists()) {
            IslandMusicHttp.download(track.picUrl + (track.picUrl.contains("?") ? "&" : "?") + "param=256y256", coverFile.toPath());
        }
        track.coverFile = coverFile;
    }

    public static Lyrics parseLrc(String text) {
        Lyrics lyrics = new Lyrics();
        if (text == null || text.isBlank()) {
            return lyrics;
        }
        String normalized = text.replace("\r\n", "\n");
        for (String rawLine : normalized.split("\n")) {
            if (!rawLine.startsWith("[") || !rawLine.contains("]")) {
                continue;
            }
            int end = rawLine.indexOf(']');
            String timeText = rawLine.substring(1, end);
            if (!timeText.contains(":")) {
                continue;
            }
            String content = rawLine.substring(end + 1).trim();
            if (content.isBlank()) {
                continue;
            }
            Lyrics.Line line = new Lyrics.Line();
            line.type = 1;
            line.timeTick = timeText;
            line.time = parseLrcTime(timeText);
            line.addWord(new Lyrics.Word(content, 0L, 0L));
            lyrics.addLine(line);
        }
        applyLineDurations(lyrics);
        return lyrics;
    }

    public static Lyrics parseYrc(String text) {
        Lyrics lyrics = new Lyrics();
        if (text == null || text.isBlank()) {
            return lyrics;
        }
        String normalized = text.replace("\r\n", "\n");
        for (String rawLine : normalized.split("\n")) {
            if (!rawLine.startsWith("[") || !rawLine.contains("]")) {
                continue;
            }
            String[] split = rawLine.split("]", 2);
            String[] head = split[0].substring(1).split(",");
            if (head.length < 2 || split.length < 2) {
                continue;
            }
            Lyrics.Line line = new Lyrics.Line();
            line.time = parseLong(head[0]);
            line.duration = parseLong(head[1]);
            for (String part : split[1].split("\\(")) {
                if (part.isBlank()) {
                    continue;
                }
                String[] wordSplit = part.split("\\)", 2);
                if (wordSplit.length < 2) {
                    continue;
                }
                String[] wordTime = wordSplit[0].split(",");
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

    private static Lyrics firstLyrics(JsonObject data, String... keys) {
        if (data == null) {
            return null;
        }
        for (String key : keys) {
            Lyrics lyrics = parseLyricsText(getString(data, key, ""));
            if (lyrics != null && !lyrics.getLines().isEmpty()) {
                return lyrics;
            }
        }
        return null;
    }

    private static Lyrics parseLyricsText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.replace("\\n", "\n").replace("\r\n", "\n").trim();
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

    private static void applyLineDurations(Lyrics lyrics) {
        for (int i = 0; i < lyrics.getLines().size(); i++) {
            Lyrics.Line line = lyrics.getLines().get(i);
            if (line.duration > 0L) {
                continue;
            }
            long nextTime = i + 1 < lyrics.getLines().size() ? lyrics.getLines().get(i + 1).time : Long.MAX_VALUE;
            if (nextTime > line.time && nextTime < Long.MAX_VALUE) {
                line.duration = nextTime - line.time;
            }
        }
    }

    private static Lyrics createFallbackLyrics(String text) {
        Lyrics lyrics = new Lyrics();
        Lyrics.Line line = new Lyrics.Line();
        line.time = 0L;
        line.duration = Long.MAX_VALUE;
        line.addWord(new Lyrics.Word(text, 0L, Long.MAX_VALUE));
        lyrics.addLine(line);
        return lyrics;
    }

    private static long parseLrcTime(String timeText) {
        try {
            String[] parts = timeText.split(":");
            int minutes = Integer.parseInt(parts[0]);
            float seconds = Float.parseFloat(parts[1]);
            return (long) (minutes * 60000L + seconds * 1000L);
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static String extractArtists(JsonArray artists, String fallback) {
        if (artists == null || artists.isEmpty()) {
            return fallback == null ? "" : fallback;
        }
        StringBuilder builder = new StringBuilder();
        for (JsonElement element : artists) {
            JsonObject artist = element.getAsJsonObject();
            if (!builder.isEmpty()) {
                builder.append(" / ");
            }
            builder.append(getString(artist, "name", ""));
        }
        return builder.toString();
    }

    private static String getString(JsonObject object, String key, String fallback) {
        return object != null && object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : fallback;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase()
                .replace("（", "(")
                .replace("）", ")")
                .replace(" ", "");
    }

    private static String normalizeSource(String source, String sourceAppId) {
        String combined = ((source == null ? "" : source) + " " + (sourceAppId == null ? "" : sourceAppId)).toLowerCase();
        if (combined.contains("qqmusic")) {
            return "qqmusic";
        }
        if (combined.contains("cloudmusic") || combined.contains("netease") || combined.contains("163")) {
            return "netease";
        }
        return "unknown";
    }

    private static String normalizeResolvedSource(String searchedSource, String fallbackSource) {
        String normalizedSearched = normalizeSource(searchedSource, "");
        return "unknown".equals(normalizedSearched) ? fallbackSource : normalizedSearched;
    }

    private static String detectRunningSource() {
        boolean qqRunning = isProcessRunning("qqmusic");
        boolean neteaseRunning = isProcessRunning("cloudmusic");
        if (qqRunning && !neteaseRunning) {
            return "qqmusic";
        }
        if (neteaseRunning && !qqRunning) {
            return "netease";
        }
        return "unknown";
    }

    private static boolean isProcessRunning(String keyword) {
        try {
            return ProcessHandle.allProcesses()
                    .map(ProcessHandle::info)
                    .map(ProcessHandle.Info::command)
                    .flatMap(java.util.Optional::stream)
                    .map(String::toLowerCase)
                    .anyMatch(command -> command.contains(keyword));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String sanitize(String text) {
        return text == null || text.isBlank() ? "track" : text.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private record OptionalLocalLyrics(boolean found, byte[] lyricsBytes, byte[] translatedLyricsBytes, String suffix) {
    }
}
