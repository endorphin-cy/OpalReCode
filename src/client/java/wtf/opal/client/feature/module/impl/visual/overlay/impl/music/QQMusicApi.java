package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.InflaterInputStream;

public final class QQMusicApi {
    private static final byte[] QQ_KEY = "!@#)(*$%123ZXC!@!@#)(NHL".getBytes(StandardCharsets.US_ASCII);
    private static final String REFERER = "https://c.y.qq.com/";
    private static final String ORIGIN = "https://y.qq.com";
    private static final String VKEYS_LYRIC_API = "https://api.vkeys.cn/v2/music/tencent/lyric";

    private QQMusicApi() {
    }

    public static IslandMusicTrack searchTrack(final String title, final String artist, final long durationMs) throws Exception {
        final JsonObject req = new JsonObject();
        final JsonObject req1 = new JsonObject();
        req1.addProperty("method", "DoSearchForQQMusicDesktop");
        req1.addProperty("module", "music.search.SearchCgiService");
        final JsonObject param = new JsonObject();
        param.addProperty("num_per_page", 20);
        param.addProperty("page_num", 1);
        param.addProperty("query", ((title == null ? "" : title) + " " + (artist == null ? "" : artist)).trim());
        param.addProperty("search_type", 0);
        req1.add("param", param);
        req.add("req_1", req1);

        final String response = IslandMusicHttp.postJson("https://u.y.qq.com/cgi-bin/musicu.fcg", req.toString(), null, REFERER, ORIGIN);
        final JsonObject root = JsonParser.parseString(response).getAsJsonObject();
        final JsonObject body = navigate(root, "req_1", "data", "body");
        final JsonArray list = body != null && body.has("song") ? body.getAsJsonObject("song").getAsJsonArray("list") : null;
        if (list == null || list.isEmpty()) {
            return null;
        }

        final JsonObject best = chooseBest(list, title, artist, durationMs);
        final IslandMusicTrack track = new IslandMusicTrack(getString(best, "id", ""));
        track.source = "qqmusic";
        track.songMid = getString(best, "mid", "");
        track.name = getString(best, "title", getString(best, "name", title));
        track.author = extractSingers(best.getAsJsonArray("singer"), artist);
        final JsonObject album = best.getAsJsonObject("album");
        if (album != null) {
            track.albumName = getString(album, "name", "");
            final String pmid = getString(album, "pmid", "");
            if (!pmid.isBlank()) {
                track.picUrl = "https://y.qq.com/music/photo_new/T002R800x800M000" + pmid + ".jpg";
            }
        }
        if (best.has("interval") && !best.get("interval").isJsonNull()) {
            track.durationMs = best.get("interval").getAsLong() * 1000L;
        }
        return track;
    }

    public static void loadLyrics(final IslandMusicTrack track) throws Exception {
        if (track == null || track.id == null || track.id.isBlank()) {
            return;
        }
        if (loadLyricsFromVKeys(track)) {
            return;
        }
        final String response = IslandMusicHttp.post("https://c.y.qq.com/qqmusic/fcgi-bin/lyric_download.fcg",
                java.util.Map.of(
                        "version", "15",
                        "miniversion", "82",
                        "lrctype", "4",
                        "musicid", track.id
                ),
                null,
                REFERER,
                ORIGIN);

        final String cleaned = response.replace("<!--", "").replace("-->", "");
        final String orig = extractXmlTag(cleaned, "content");
        final String trans = extractXmlTag(cleaned, "contentts");
        final String roma = extractXmlTag(cleaned, "contentroma");

        final String lyricQrc = decodeQrc(orig);
        final String transQrc = decodeQrc(trans);
        final String romaQrc = decodeQrc(roma);

        if (!lyricQrc.isBlank()) {
            track.lyrics = IslandMusicApi.parseLrc(convertQrcToLrc(lyricQrc));
        }
        if (!transQrc.isBlank()) {
            track.translatedLyrics = IslandMusicApi.parseLrc(convertQrcToLrc(transQrc));
        }
        if (!romaQrc.isBlank()) {
            track.romanizedLyrics = IslandMusicApi.parseLrc(convertQrcToLrc(romaQrc));
        }
    }

    private static boolean loadLyricsFromVKeys(final IslandMusicTrack track) {
        try {
            final String url = buildVKeysLyricUrl(track);
            if (url == null) {
                return false;
            }
            final String response = IslandMusicHttp.get(url, null, "https://doc.vkeys.cn/", "https://doc.vkeys.cn");
            final JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            if (!root.has("code") || root.get("code").getAsInt() != 200 || !root.has("data") || root.get("data").isJsonNull()) {
                return false;
            }

            final JsonObject data = root.getAsJsonObject("data");
            final Lyrics lyric = parseApiLyrics(data, false);
            final Lyrics translated = parseApiTranslatedLyrics(data);
            final Lyrics romanized = parseApiRomanizedLyrics(data);

            boolean loaded = false;
            if (lyric != null && !lyric.getLines().isEmpty()) {
                track.lyrics = lyric;
                loaded = true;
            }
            if (translated != null && !translated.getLines().isEmpty()) {
                track.translatedLyrics = translated;
                loaded = true;
            }
            if (romanized != null && !romanized.getLines().isEmpty()) {
                track.romanizedLyrics = romanized;
            }
            return loaded;
        } catch (final Exception ignored) {
            return false;
        }
    }

    private static String buildVKeysLyricUrl(final IslandMusicTrack track) {
        if (track == null) {
            return null;
        }
        if (track.id != null && !track.id.isBlank()) {
            return VKEYS_LYRIC_API + "?id=" + track.id;
        }
        if (track.songMid != null && !track.songMid.isBlank()) {
            return VKEYS_LYRIC_API + "?mid=" + track.songMid;
        }
        return null;
    }

    private static Lyrics parseApiTranslatedLyrics(final JsonObject data) {
        return firstLyrics(data,
                "trans",
                "transLyric",
                "translatedLyric",
                "translatedLyrics",
                "translrc",
                "transLrc",
                "fy",
                "fyLyric");
    }

    private static Lyrics parseApiRomanizedLyrics(final JsonObject data) {
        return firstLyrics(data,
                "roma",
                "romaLyric",
                "romanLyric",
                "romanizedLyric",
                "romanizedLyrics",
                "romalrc",
                "romaLrc",
                "phoneticLyric");
    }

    private static Lyrics parseApiLyrics(final JsonObject data, final boolean preferTimed) {
        if (data == null) {
            return null;
        }
        final String[] timedCandidates = new String[]{
                "lyric",
                "lyricLine",
                "lyricLines",
                "lyricLineText",
                "wordLyric",
                "wordLyrics",
                "verbatimLyric",
                "qrc",
                "qrcLyric"
        };
        final String[] plainCandidates = new String[]{
                "lrc",
                "lyricText",
                "plainLyric",
                "text"
        };
        final Lyrics primary = preferTimed ? firstLyrics(data, timedCandidates) : firstLyrics(data, plainCandidates);
        if (primary != null && !primary.getLines().isEmpty()) {
            return primary;
        }
        final Lyrics fallback = preferTimed ? firstLyrics(data, plainCandidates) : firstLyrics(data, timedCandidates);
        if (fallback != null && !fallback.getLines().isEmpty()) {
            return fallback;
        }
        return null;
    }

    private static Lyrics firstLyrics(final JsonObject data, final String... keys) {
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
            lyrics = IslandMusicApi.parseYrc(normalized);
            if (!lyrics.getLines().isEmpty()) {
                return lyrics;
            }
        }
        lyrics = IslandMusicApi.parseLrc(normalized);
        return lyrics.getLines().isEmpty() ? null : lyrics;
    }

    public static Lyrics parseCachedQrc(final byte[] encryptedBytes) {
        final String qrc = decodeQrc(encryptedBytes);
        if (qrc.isBlank()) {
            return new Lyrics();
        }
        return IslandMusicApi.parseLrc(convertQrcToLrc(qrc));
    }

    private static JsonObject chooseBest(final JsonArray list, final String title, final String artist, final long durationMs) {
        final String expectedTitle = normalize(title);
        final String expectedArtist = normalize(artist);
        JsonObject best = list.get(0).getAsJsonObject();
        int bestScore = Integer.MIN_VALUE;
        for (final JsonElement element : list) {
            final JsonObject candidate = element.getAsJsonObject();
            final String candidateTitle = normalize(getString(candidate, "title", getString(candidate, "name", "")));
            final String candidateArtist = normalize(extractSingers(candidate.getAsJsonArray("singer"), ""));
            final long candidateDuration = candidate.has("interval") && !candidate.get("interval").isJsonNull()
                    ? candidate.get("interval").getAsLong() * 1000L
                    : 0L;
            int score = 0;
            if (candidateTitle.equals(expectedTitle)) {
                score += 120;
            } else if (candidateTitle.contains(expectedTitle) || expectedTitle.contains(candidateTitle)) {
                score += 80;
            }

            if (expectedArtist.isBlank()) {
                score += 20;
            } else if (candidateArtist.equals(expectedArtist)) {
                score += 90;
            } else if (candidateArtist.contains(expectedArtist) || expectedArtist.contains(candidateArtist)) {
                score += 55;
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

    private static String decodeQrc(final String encrypted) {
        try {
            if (encrypted == null || encrypted.isBlank()) {
                return "";
            }
            final String trimmed = encrypted.trim();
            if (!isHex(trimmed)) {
                return trimmed;
            }
            return decodeQrc(hexToBytes(trimmed));
        } catch (final Exception ignored) {
            return "";
        }
    }

    private static String decodeQrc(final byte[] encryptedBytes) {
        try {
            if (encryptedBytes == null || encryptedBytes.length == 0) {
                return "";
            }
            final Cipher cipher = Cipher.getInstance("DESede/ECB/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(QQ_KEY, "DESede"));
            final byte[] decrypted = cipher.doFinal(encryptedBytes);
            try (InflaterInputStream inflater = new InflaterInputStream(new ByteArrayInputStream(decrypted))) {
                return new String(inflater.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (final Exception ignored) {
            return "";
        }
    }

    private static String convertQrcToLrc(final String qrc) {
        if (qrc == null || qrc.isBlank()) {
            return "";
        }
        String lyricContent = extractLyricContent(qrc);
        if (lyricContent.isBlank()) {
            lyricContent = qrc;
        }
        final StringBuilder out = new StringBuilder();
        for (final String rawLine : lyricContent.replace("\r\n", "\n").split("\n")) {
            if (rawLine.isBlank() || !rawLine.startsWith("[")) {
                continue;
            }
            final int prefixEnd = rawLine.indexOf(']');
            if (prefixEnd < 0) {
                continue;
            }
            final String prefix = rawLine.substring(0, prefixEnd + 1);
            final String content = rawLine.substring(prefixEnd + 1).replaceAll("\\(\\d+,\\d+\\)", "");
            if (!content.isBlank()) {
                out.append(toLrcTimestamp(prefix)).append(content.trim()).append('\n');
            }
        }
        return out.toString();
    }

    private static String toLrcTimestamp(final String qrcPrefix) {
        try {
            final String inner = qrcPrefix.substring(1, qrcPrefix.length() - 1);
            final long ms = Long.parseLong(inner.split(",")[0].trim());
            final long minutes = ms / 60000L;
            final long seconds = (ms % 60000L) / 1000L;
            final long centis = (ms % 1000L) / 10L;
            return String.format("[%02d:%02d.%02d]", minutes, seconds, centis);
        } catch (final Exception ignored) {
            return "[00:00.00]";
        }
    }

    private static String extractXmlTag(final String xml, final String tag) {
        final java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("<" + tag + ">(.*?)</" + tag + ">", java.util.regex.Pattern.DOTALL)
                .matcher(xml);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private static String extractLyricContent(final String xml) {
        final java.util.regex.Matcher attr = java.util.regex.Pattern.compile("LyricContent=\"([^\"]*)\"", java.util.regex.Pattern.DOTALL).matcher(xml);
        if (attr.find()) {
            return attr.group(1);
        }
        final java.util.regex.Matcher node = java.util.regex.Pattern.compile("<Lyric_1[^>]*>(.*?)</Lyric_1>", java.util.regex.Pattern.DOTALL).matcher(xml);
        return node.find() ? node.group(1) : "";
    }

    private static JsonObject navigate(final JsonObject root, final String... keys) {
        JsonObject current = root;
        for (int i = 0; i < keys.length; i++) {
            if (current == null || !current.has(keys[i]) || current.get(keys[i]).isJsonNull()) {
                return null;
            }
            if (i == keys.length - 1) {
                return current.getAsJsonObject(keys[i]);
            }
            current = current.getAsJsonObject(keys[i]);
        }
        return current;
    }

    private static String extractSingers(final JsonArray singers, final String fallback) {
        if (singers == null || singers.isEmpty()) {
            return fallback == null ? "" : fallback;
        }
        final StringBuilder builder = new StringBuilder();
        for (final JsonElement singer : singers) {
            if (!builder.isEmpty()) {
                builder.append(" / ");
            }
            builder.append(getString(singer.getAsJsonObject(), "name", ""));
        }
        return builder.toString();
    }

    private static String getString(final JsonObject object, final String key, final String fallback) {
        return object != null && object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : fallback;
    }

    private static String normalize(final String text) {
        return text == null ? "" : text.trim().toLowerCase().replace(" ", "");
    }

    private static boolean isHex(final String value) {
        return value != null && !value.isBlank() && (value.length() % 2) == 0 && value.matches("[0-9a-fA-F]+");
    }

    private static byte[] hexToBytes(final String hex) {
        final byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < hex.length(); i += 2) {
            out[i / 2] = (byte) Integer.parseInt(hex.substring(i, i + 2), 16);
        }
        return out;
    }
}
