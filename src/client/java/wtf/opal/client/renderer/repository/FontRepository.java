package wtf.opal.client.renderer.repository;

import net.fabricmc.loader.impl.launch.knot.Knot;
import wtf.opal.client.renderer.text.NVGTextRenderer;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;

public final class FontRepository {

    private static final HashMap<String, NVGTextRenderer> TEXT_RENDERER_MAP = new HashMap<>();

    public static NVGTextRenderer getFont(final String name) {
        if (TEXT_RENDERER_MAP.containsKey(name))
            return TEXT_RENDERER_MAP.get(name);

        final InputStream pathURL = Knot.getLauncher().getTargetClassLoader().getResourceAsStream("assets/opal/fonts/" + name + ".ttf");

        if (pathURL != null) {
            TEXT_RENDERER_MAP.put(name, new NVGTextRenderer(name, pathURL));

            return TEXT_RENDERER_MAP.get(name);
        }

        throw new RuntimeException("Font not found: " + name);
    }

    /**
     * Best-effort CJK-capable font for NVG text rendering.
     * We prefer shipping fonts in assets, but fall back to common Windows fonts so Chinese, Japanese and Korean text render.
     */
    public static NVGTextRenderer getChineseFont() {
        return loadSystemFont(
                "sys-cjk",
                "cjk.ttf",
                new String[]{
                        "NotoSansSC-VF.ttf",
                        "Noto Sans SC Medium (TrueType).otf",
                        "Noto Sans SC Bold (TrueType).otf",
                        "Noto Sans SC (TrueType).otf",
                        "msyh.ttc",
                        "msyhbd.ttc",
                        "microsoftyahei.ttc",
                        "Deng.ttf",
                        "Dengb.ttf",
                        "simhei.ttf",
                        "simsun.ttc",
                        "simsunb.ttf"
                },
                "productsans-medium"
        );
    }

    public static NVGTextRenderer getJapaneseFont() {
        return loadSystemFont(
                "sys-jp",
                "jp.ttf",
                new String[]{
                        "YuGothR.ttc",
                        "YuGothL.ttc",
                        "YuGothM.ttc",
                        "YuGothB.ttc",
                        "meiryo.ttc",
                        "meiryob.ttc",
                        "msgothic.ttc"
                },
                "productsans-medium"
        );
    }

    public static NVGTextRenderer getKoreanFont() {
        return loadSystemFont(
                "sys-kr",
                "kr.ttf",
                new String[]{
                        "malgun.ttf",
                        "malgunbd.ttf",
                        "malgunsl.ttf",
                        "gulim.ttc",
                        "batang.ttc"
                },
                "productsans-medium"
        );
    }

    private static NVGTextRenderer loadSystemFont(final String cacheKey, final String assetName, final String[] candidates, final String fallbackFontName) {
        if (TEXT_RENDERER_MAP.containsKey(cacheKey)) {
            return TEXT_RENDERER_MAP.get(cacheKey);
        }

        try {
            final InputStream asset = Knot.getLauncher().getTargetClassLoader()
                    .getResourceAsStream("assets/opal/fonts/" + assetName);
            if (asset != null) {
                final NVGTextRenderer r = new NVGTextRenderer(cacheKey, asset);
                TEXT_RENDERER_MAP.put(cacheKey, r);
                return r;
            }
        } catch (Throwable ignored) {
        }

        final Path winFonts = Paths.get("C:\\Windows\\Fonts");
        for (final String filename : candidates) {
            try {
                final Path p = winFonts.resolve(filename);
                if (!Files.exists(p)) {
                    continue;
                }
                try (InputStream in = new FileInputStream(p.toFile())) {
                    final NVGTextRenderer r = new NVGTextRenderer(cacheKey, in);
                    TEXT_RENDERER_MAP.put(cacheKey, r);
                    return r;
                }
            } catch (IOException ignored) {
            }
        }

        final NVGTextRenderer r = getFont(fallbackFontName);
        TEXT_RENDERER_MAP.put(cacheKey, r);
        return r;
    }
}
