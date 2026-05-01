package dev.aicoder.mod.modules.impl.client.island;

import dev.aicoder.api.utils.skia.Skia;
import dev.aicoder.api.utils.skia.font.FontHelper;
import io.github.humbleui.skija.Font;
import java.awt.Color;

public class MusicAnimationContent implements IslandContent {
    private static final String CJK_FONT = "C:\\Windows\\Fonts\\simhei.ttf";
    private static final String CJK_BOLD_FONT = "C:\\Windows\\Fonts\\msyhbd.ttc";
    private static final float TITLE_SIZE = 5.1f;
    private static final float MESSAGE_SIZE = 5.6f;
    private static final float ICON_SIZE = 20.0f;
    private static final float TEXT_X = 26.0f;
    private String message = "";
    private boolean enabled;
    private long until;

    public void show(String message, boolean enabled, long durationMs) {
        this.message = message == null || message.isBlank() ? "Music" : message;
        this.enabled = enabled;
        this.until = System.currentTimeMillis() + Math.max(900L, durationMs);
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean shouldDisplay() {
        return System.currentTimeMillis() < until;
    }

    @Override
    public float getWidth() {
        Font bodyFont = FontHelper.loadSystem(CJK_BOLD_FONT, MESSAGE_SIZE);
        return Math.max(176.0f, Skia.getStringWidth(message, bodyFont) + 40.0f);
    }

    @Override
    public float getHeight() {
        return 28.0f;
    }

    @Override
    public void render(float x, float y) {
        Color accent = enabled ? IslandManager.getThemeColor() : new Color(255, 110, 110, 255);
        float iconX = x + 4.0f;
        float iconY = y + (getHeight() - ICON_SIZE) * 0.5f;
        if (enabled) {
            IslandManager.drawCheckIcon(iconX, iconY, ICON_SIZE, accent);
        } else {
            IslandManager.drawCrossIcon(iconX, iconY, ICON_SIZE, accent);
        }
        Skia.drawSystemText("Music", x + TEXT_X, y + 4.9f, Color.WHITE, CJK_BOLD_FONT, TITLE_SIZE);
        Skia.drawSystemText(message, x + TEXT_X, y + 15.8f, new Color(235, 235, 235, 255), CJK_BOLD_FONT, MESSAGE_SIZE);
    }
}
