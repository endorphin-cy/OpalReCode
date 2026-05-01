package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;

public final class IslandMusicHttp {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(12))
            .build();

    private IslandMusicHttp() {
    }

    public static String get(final String url, final String cookie) throws IOException, InterruptedException {
        return get(url, cookie, null, null);
    }

    public static String get(final String url, final String cookie, final String referer, final String origin) throws IOException, InterruptedException {
        final HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .header("User-Agent", "Mozilla/5.0")
                .header("Accept", "*/*");
        if (cookie != null && !cookie.isBlank()) {
            builder.header("Cookie", cookie);
        }
        if (referer != null && !referer.isBlank()) {
            builder.header("Referer", referer);
        }
        if (origin != null && !origin.isBlank()) {
            builder.header("Origin", origin);
        }
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
    }

    public static String post(final String url, final Map<String, String> params, final String cookie) throws IOException, InterruptedException {
        return post(url, params, cookie, null, null);
    }

    public static String post(final String url, final Map<String, String> params, final String cookie, final String referer, final String origin) throws IOException, InterruptedException {
        final StringBuilder body = new StringBuilder();
        for (final Map.Entry<String, String> entry : params.entrySet()) {
            if (!body.isEmpty()) {
                body.append('&');
            }
            body.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }
        final HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Mozilla/5.0")
                .header("Accept", "*/*")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        if (cookie != null && !cookie.isBlank()) {
            builder.header("Cookie", cookie);
        }
        if (referer != null && !referer.isBlank()) {
            builder.header("Referer", referer);
        }
        if (origin != null && !origin.isBlank()) {
            builder.header("Origin", origin);
        }
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
    }

    public static String postJson(final String url, final String json, final String cookie, final String referer, final String origin) throws IOException, InterruptedException {
        final HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Mozilla/5.0")
                .header("Accept", "*/*")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json == null ? "{}" : json, StandardCharsets.UTF_8));
        if (cookie != null && !cookie.isBlank()) {
            builder.header("Cookie", cookie);
        }
        if (referer != null && !referer.isBlank()) {
            builder.header("Referer", referer);
        }
        if (origin != null && !origin.isBlank()) {
            builder.header("Origin", origin);
        }
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
    }

    public static void download(final String url, final Path target) throws IOException, InterruptedException {
        Files.createDirectories(target.getParent());
        final HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .header("User-Agent", "Mozilla/5.0")
                .header("Accept", "*/*")
                .build();
        final HttpResponse<InputStream> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
        final Path part = target.resolveSibling(target.getFileName() + ".part");
        try (InputStream inputStream = response.body()) {
            Files.copy(inputStream, part, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
    }
}
