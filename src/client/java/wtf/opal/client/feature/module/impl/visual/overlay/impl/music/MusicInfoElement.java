package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import net.minecraft.client.gui.DrawContext;
import com.ibm.icu.impl.Pair;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.image.NVGImageRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.repository.ImageRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;
import wtf.opal.utility.render.animation.Animation;
import wtf.opal.utility.render.animation.Easing;

import java.nio.file.Path;

import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_TOP;
import static wtf.opal.client.Constants.mc;

public final class MusicInfoElement implements IOverlayElement {

    private static final NVGTextRenderer HEADER_FONT = FontRepository.getFont("productsans-bold");
    private static final NVGTextRenderer TITLE_FONT = FontRepository.getChineseFont();
    private static final NVGTextRenderer BODY_FONT = FontRepository.getChineseFont();
    private static final NVGTextRenderer JAPANESE_FONT = FontRepository.getJapaneseFont();
    private static final NVGTextRenderer KOREAN_FONT = FontRepository.getKoreanFont();
    private static final NVGTextRenderer TIME_FONT = FontRepository.getFont("productsans-bold");

    private final MusicInfoSettings settings;
    private final MusicStateManager music = MusicStateManager.getInstance();
    private final Animation progressAnimation = new Animation(Easing.EASE_OUT_EXPO, 250);

    public MusicInfoElement(final OverlayModule module) {
        this.settings = new MusicInfoSettings(module);
        this.progressAnimation.setValue(0);
    }

    @Override
    public void render(final DrawContext context, final float delta, final boolean isBloom) {
        if (!this.music.isConnected()) {
            return;
        }

        final IslandMusicTrack track = this.music.getTrack();
        if (track == null) {
            return;
        }

        final float scale = this.settings.getScale();
        final ScreenPositionProperty pos = this.settings.getScreenPosition();
        final float xOffset = this.settings.getXOffset();
        final float yOffset = this.settings.getYOffset();

        final String header = "Music Info:";
        final String title = safeText(track.name, "Unknown Track");
        final String meta = safeText(this.music.getMetaText(), "Waiting for player");
        final long posMs = this.music.getCurrentTimeMs();
        final long durMs = track.durationMs > 0L ? track.durationMs : posMs;
        final String time = formatTime(posMs) + " / " + formatTime(durMs);

        final boolean showTimeInfo = this.settings.isShowTimeInfo();
        final boolean showProgressBar = this.settings.isShowProgressBar() && durMs > 0L;
        final boolean showLyrics = this.settings.isShowLyrics();
        final boolean showSecondary = showLyrics && this.settings.isShowSecondaryLyric();

        final String lyricPrimary = showLyrics ? safeText(this.music.getCurrentLyricText(), "") : "";
        final String lyricSecondary = showSecondary ? safeText(this.music.getSecondaryLyricText(), "") : "";

        final float padding = 7.0F;
        final float coverSize = 24.0F;
        final float gap = 6.0F;
        final float titleSize = 9.5F;
        final float bodySize = 7.0F;
        final float timeSize = 6.5F;
        final float headerSize = 11.5F;
        final float dividerGap = 7.0F;
        final float lineGap = 1.0F;
        final float lyricSize = 7.0F;
        final float lyricSecondarySize = 6.5F;
        final float progressH = 2.5F;
        final float progressGap = 3.0F;

        final float headerH = HEADER_FONT.getStringHeight("A", headerSize);
        final float titleH = TITLE_FONT.getStringHeight("A", titleSize);
        final float bodyH = BODY_FONT.getStringHeight("A", bodySize);
        final float timeW = TIME_FONT.getStringWidth(time, timeSize);
        final float lyricW = lyricPrimary.isBlank() ? 0.0F : measureLocalizedWidth(lyricPrimary, lyricSize);
        final float lyric2W = lyricSecondary.isBlank() ? 0.0F : measureLocalizedWidth(lyricSecondary, lyricSecondarySize);
        final float textW = Math.max(
                measureLocalizedWidth(title, titleSize),
                Math.max(
                        measureLocalizedWidth(meta, bodySize),
                        Math.max(timeW, Math.max(lyricW, lyric2W))
                )
        );

        float textBlockH = titleH + lineGap + bodyH;
        if (showTimeInfo) {
            textBlockH += lineGap + timeSize + 1.0F;
        }
        if (showProgressBar) {
            textBlockH += progressGap + progressH;
        }
        if (showLyrics && !lyricPrimary.isBlank()) {
            textBlockH += 2.0F + lyricSize;
            if (showSecondary && !lyricSecondary.isBlank()) {
                textBlockH += 1.0F + lyricSecondarySize;
            }
        }
        final float textBlockHFinal = textBlockH;
        final float contentH = Math.max(coverSize, textBlockHFinal);
        final float width = Math.max(160.0F, padding * 2.0F + coverSize + gap + Math.max(textW, timeW) + 6.0F);
        final float height = padding * 2.0F + headerH + dividerGap + contentH + 4.0F;

        final float x = pos.getScaledX() + xOffset;
        final float y = pos.getScaledY() + yOffset;

        pos.setWidth(width * scale);
        pos.setHeight(height * scale);

        NVGRenderer.scale(scale, x, y, 0, 0, () -> {
            NVGRenderer.roundedRect(x, y, width, height, 14.0F, NVGRenderer.BLUR_PAINT);
            NVGRenderer.roundedRect(x, y, width, height, 14.0F, 0x80090909);

            if (isBloom) {
                return;
            }

            HEADER_FONT.drawString(header, x + padding, y + padding, headerSize, ColorUtility.getHudTextColor(1.0F), false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
            NVGRenderer.rect(x + padding, y + padding + headerH + 3.0F, width - (padding * 2.0F), 1.0F, 0x44FFFFFF);

            final float contentTop = y + padding + headerH + dividerGap;
            final float coverX = x + padding;
            final float coverY = contentTop + Math.max(0.0F, (contentH - coverSize) * 0.5F);
            final float textX = coverX + coverSize + gap;

            renderCover(track, coverX, coverY, coverSize);

            final float titleY = contentTop + Math.max(0.0F, (contentH - textBlockHFinal) * 0.5F);
            float cy = titleY;
            final float metaY = cy + titleH + lineGap;
            cy = metaY;

            drawLocalizedTextBold(title, textX, titleY, titleSize, ColorUtility.getHudTextColor(1.0F));
            drawLocalizedTextBold(meta, textX, metaY, bodySize, ColorUtility.getHudMutedTextColor(0.95F));

            cy += bodyH;

            if (showTimeInfo) {
                cy += lineGap;
                final float timeY = cy;
                final float timeWidth = TIME_FONT.getStringWidth(time, timeSize);
                drawBold(TIME_FONT, time, x + width - padding - timeWidth, timeY, timeSize, ColorUtility.getHudMutedTextColor(0.95F));
                cy += timeSize;
            }

            if (showProgressBar) {
                cy += progressGap;
                final float destination = durMs > 0L ? (float) posMs / (float) durMs : 0.0F;
                this.progressAnimation.run(destination);

                final float barX = textX;
                final float barY = cy;
                final float barW = (x + width - padding) - barX;
                final float barRadius = 1.0F;

                NVGRenderer.roundedRect(barX, barY, barW, progressH, barRadius, ColorUtility.applyOpacity(0xFF000000, 0.20F));

                final float progress = Math.max(0.0F, Math.min(1.0F, this.progressAnimation.getValue()));
                if (progress > 0.001F) {
                    final Pair<Integer, Integer> theme = ColorUtility.getClientTheme();
                    NVGRenderer.roundedRectGradient(
                            barX,
                            barY,
                            barW * progress,
                            progressH,
                            barRadius,
                            ColorUtility.applyOpacity(theme.first, 0.85F),
                            ColorUtility.applyOpacity(theme.second, 0.85F),
                            0
                    );
                }

                cy += progressH;
            }

            if (showLyrics && !lyricPrimary.isBlank()) {
                cy += 2.0F;
                drawLocalizedTextBold(lyricPrimary, textX, cy, lyricSize, ColorUtility.getHudTextColor(1.0F));
                cy += lyricSize;

                if (showSecondary && !lyricSecondary.isBlank()) {
                    cy += 1.0F;
                    drawLocalizedTextBold(lyricSecondary, textX, cy, lyricSecondarySize, ColorUtility.getHudMutedTextColor(0.92F));
                }
            }
        });
    }

    @Override
    public boolean isActive() {
        return this.settings.isEnabled() && !mc.getDebugHud().shouldShowDebugHud();
    }

    @Override
    public boolean isBloom() {
        return true;
    }

    private void renderCover(final IslandMusicTrack track, final float x, final float y, final float size) {
        final int bg = this.music.isPlaying() ? 0xFF7C4DFF : 0xFF4C6FFF;
        NVGRenderer.roundedRect(x, y, size, size, 6.0F, ColorUtility.applyOpacity(bg, 56));

        if (track.coverFile != null) {
            final Path path = track.coverFile.toPath();
            final NVGImageRenderer image = ImageRepository.getImage(path, 0);
            if (image != null) {
                image.drawRoundedImage(x, y, size, size, 6.0F);
                return;
            }
        }

        TITLE_FONT.drawString("M", x + 7.5F, y + 4.5F, 8.5F, ColorUtility.getHudTextColor(1.0F), false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
    }

    private static String safeText(final String value, final String fallback) {
        if (value == null || value.isBlank()) {
            return fallback == null ? "" : fallback;
        }
        return value.trim();
    }

    private static String formatTime(final long ms) {
        final long totalSeconds = Math.max(0L, ms / 1000L);
        final long seconds = totalSeconds % 60L;
        final long minutes = (totalSeconds / 60L) % 60L;
        final long hours = totalSeconds / 3600L;
        if (hours > 0L) {
            return hours + ":" + String.format("%02d:%02d", minutes, seconds);
        }
        return minutes + ":" + String.format("%02d", seconds);
    }

    private void drawLocalizedTextBold(final String text, final float x, final float y, final float size, final int color) {
        float cursor = x;
        NVGTextRenderer currentFont = null;
        final StringBuilder segment = new StringBuilder();

        for (int i = 0; i < text.length(); ) {
            final int codePoint = text.codePointAt(i);
            final NVGTextRenderer nextFont = selectFont(codePoint);
            final int charCount = Character.charCount(codePoint);
            final String glyph = text.substring(i, i + charCount);

            if (currentFont != null && currentFont != nextFont) {
                cursor = drawSegmentBold(currentFont, segment.toString(), cursor, y, size, color);
                segment.setLength(0);
            }

            currentFont = nextFont;
            segment.append(glyph);
            i += charCount;
        }

        if (currentFont != null && !segment.isEmpty()) {
            drawSegmentBold(currentFont, segment.toString(), cursor, y, size, color);
        }
    }

    private float measureLocalizedWidth(final String text, final float size) {
        float width = 0.0F;
        NVGTextRenderer currentFont = null;
        final StringBuilder segment = new StringBuilder();

        for (int i = 0; i < text.length(); ) {
            final int codePoint = text.codePointAt(i);
            final NVGTextRenderer nextFont = selectFont(codePoint);
            final int charCount = Character.charCount(codePoint);
            final String glyph = text.substring(i, i + charCount);

            if (currentFont != null && currentFont != nextFont) {
                width += currentFont.getStringWidth(segment.toString(), size);
                segment.setLength(0);
            }

            currentFont = nextFont;
            segment.append(glyph);
            i += charCount;
        }

        if (currentFont != null && !segment.isEmpty()) {
            width += currentFont.getStringWidth(segment.toString(), size);
        }

        return width;
    }

    private float drawSegment(final NVGTextRenderer font, final String segment, final float x, final float y, final float size, final int color) {
        return font.drawString(segment, x, y, size, color, false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
    }

    private void drawBold(final NVGTextRenderer font, final String text, final float x, final float y, final float size, final int color) {
        // Best-effort "bold" for fonts without a bold face: draw twice with a tiny x offset.
        font.drawString(text, x, y, size, color, false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
        font.drawString(text, x + 0.55F, y, size, color, false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
    }

    private float drawSegmentBold(final NVGTextRenderer font, final String segment, final float x, final float y, final float size, final int color) {
        final float endX = font.drawString(segment, x, y, size, color, false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
        font.drawString(segment, x + 0.55F, y, size, color, false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
        return endX;
    }

    private NVGTextRenderer selectFont(final int codePoint) {
        return switch (Character.UnicodeScript.of(codePoint)) {
            case HANGUL -> KOREAN_FONT;
            case HIRAGANA, KATAKANA -> JAPANESE_FONT;
            default -> TITLE_FONT;
        };
    }
}
