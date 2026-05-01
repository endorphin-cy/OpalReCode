package dev.aicoder.mod.modules.impl.client.island;

import dev.aicoder.api.utils.skia.Skia;
import dev.aicoder.api.utils.skia.font.FontHelper;
import dev.aicoder.mod.modules.impl.client.IslandMusic;
import dev.aicoder.mod.modules.impl.client.music.IslandMusicTrack;
import io.github.humbleui.skija.Font;

import java.awt.Color;

public class MusicContent implements IslandContent {
    private static final String CJK_FONT = "C:\\Windows\\Fonts\\simhei.ttf";
    private static final String CJK_BOLD_FONT = "C:\\Windows\\Fonts\\msyhbd.ttc";
    private static final float TITLE_SIZE = 5.8f;
    private static final float META_SIZE = 4.8f;
    private static final float NETEASE_META_SIZE = 6.6f;
    private static final float LYRIC_SIZE = 6.4f;
    private static final float COVER_SIZE = 22.0f;
    private static final float H_PADDING = 6.0f;
    private static final float CONTENT_GAP = 6.0f;

    @Override
    public int getPriority() {
        return 72;
    }

    @Override
    public boolean shouldDisplay() {
        return IslandMusic.INSTANCE != null
                && IslandMusic.INSTANCE.isOn()
                && IslandMusic.INSTANCE.isConnected();
    }

    @Override
    public float getWidth() {
        IslandMusic module = IslandMusic.INSTANCE;
        IslandMusicTrack track = module.getTrack();
        Font titleFont = FontHelper.loadSystem(CJK_BOLD_FONT, TITLE_SIZE);
        Font metaFont = FontHelper.loadSystem(CJK_BOLD_FONT, module.isNetEaseSource() ? NETEASE_META_SIZE : META_SIZE);
        Font lyricFont = FontHelper.loadSystem(CJK_BOLD_FONT, LYRIC_SIZE);
        boolean showLyric = module.shouldShowLyricLine();

        String title = buildTitle(module, track != null && !track.name.isBlank() ? track.name : module.getStatus());
        String meta = module.getMetaText();
        String lyric = showLyric ? module.getCurrentLyricText() : "";

        float textWidth = Math.max(Skia.getStringWidth(title, titleFont), Skia.getStringWidth(meta, metaFont));
        if (showLyric && !lyric.isBlank()) {
            textWidth = Math.max(textWidth, Skia.getStringWidth(lyric, lyricFont));
        }
        float minTextWidth = showLyric ? 88.0f : 88.0f;
        float width = H_PADDING * 2.0f + COVER_SIZE + CONTENT_GAP + Math.max(minTextWidth, textWidth);
        return Math.max(212.0f, Math.min(286.0f, width));
    }

    @Override
    public float getHeight() {
        return 46.0f;
    }

    @Override
    public void render(float x, float y) {
        IslandMusic module = IslandMusic.INSTANCE;
        IslandMusicTrack track = module.getTrack();
        Font titleFont = FontHelper.loadSystem(CJK_BOLD_FONT, TITLE_SIZE);
        Font metaFont = FontHelper.loadSystem(CJK_BOLD_FONT, module.isNetEaseSource() ? NETEASE_META_SIZE : META_SIZE);
        Font lyricFont = FontHelper.loadSystem(CJK_BOLD_FONT, LYRIC_SIZE);
        boolean showLyric = module.shouldShowLyricLine();

        float coverX = x + H_PADDING;
        float coverY = y + (getHeight() - COVER_SIZE) * 0.5f;
        renderCover(track, coverX, coverY);

        float textX = coverX + COVER_SIZE + CONTENT_GAP;
        float textWidth = getWidth() - (textX - x) - H_PADDING;
        float titleY = y + 5.4f;
        float metaY = y + (module.isNetEaseSource() ? 23.0f : 14.2f);
        float lyricY = y + 26.8f;

        String title = Skia.getLimitText(buildTitle(module, track != null && !track.name.isBlank() ? track.name : module.getStatus()), titleFont, textWidth);
        String meta = Skia.getLimitText(module.getMetaText(), metaFont, textWidth);
        String lyric = showLyric ? Skia.getLimitText(module.getCurrentLyricText(), lyricFont, textWidth) : "";

        Skia.drawSystemText(title, textX, titleY, Color.WHITE, CJK_BOLD_FONT, TITLE_SIZE);
        if (module.isNetEaseSource()) {
            Skia.drawSystemText(meta, textX, metaY, new Color(0, 0, 0, 235), CJK_BOLD_FONT, NETEASE_META_SIZE);
        } else {
            Skia.drawSystemText(meta, textX, metaY, new Color(210, 210, 210, 255), CJK_BOLD_FONT, META_SIZE);
        }
        if (showLyric && !lyric.isBlank()) {
            Skia.drawSystemText(lyric, textX, lyricY, new Color(0, 0, 0, 235), CJK_BOLD_FONT, LYRIC_SIZE);
        }
    }

    private void renderCover(IslandMusicTrack track, float x, float y) {
        float radius = 5.0f;
        if (track != null && track.coverFile != null && track.coverFile.exists()) {
            Skia.drawRoundedImage(track.coverFile, x, y, COVER_SIZE, COVER_SIZE, radius);
            return;
        }

        Color theme = IslandManager.getThemeColor();
        Skia.drawRoundedRect(x, y, COVER_SIZE, COVER_SIZE, radius, new Color(theme.getRed(), theme.getGreen(), theme.getBlue(), 76));
        Font iconFont = FontHelper.loadSystem(CJK_BOLD_FONT, 9.2f);
        float iconX = x + (COVER_SIZE - Skia.getStringWidth("M", iconFont)) * 0.5f;
        Skia.drawText("M", iconX, y + 6.4f, Color.WHITE, iconFont);
    }

    private String buildTitle(IslandMusic module, String title) {
        return (module.isPlaying() ? "Playing: " : "Paused: ") + title;
    }
}
