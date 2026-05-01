package dev.aicoder.mod.modules.impl.client.island;

import java.awt.Color;

public class WinContent implements IslandContent {
    private String message = "";
    private long until;

    public void show(String message, long durationMs) {
        this.message = message == null ? "Success" : message;
        this.until = System.currentTimeMillis() + Math.max(800L, durationMs);
    }

    @Override
    public int getPriority() {
        return 120;
    }

    @Override
    public boolean shouldDisplay() {
        return System.currentTimeMillis() < until;
    }

    @Override
    public float getWidth() {
        return Math.max(IslandManager.SHELL_MIN_WIDTH, IslandManager.compactBodyWidth(message) + 38.0f);
    }

    @Override
    public float getHeight() {
        return IslandManager.SHELL_MIN_HEIGHT;
    }

    @Override
    public void render(float x, float y) {
        IslandManager.drawCheckIcon(x + IslandManager.CONTENT_PADDING_X, y + IslandManager.CONTENT_PADDING_Y, 8.0f, IslandManager.getThemeColor());
        IslandManager.drawCompactTitle("Success", x + IslandManager.TEXT_OFFSET_X, y + 4.7f, Color.WHITE);
        IslandManager.drawCompactBody(message, x + IslandManager.TEXT_OFFSET_X, y + 10.1f, new Color(210, 210, 210, 255));
    }
}
