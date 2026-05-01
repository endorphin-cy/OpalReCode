package dev.aicoder.mod.modules.impl.client.island;

import java.awt.Color;

public class ChestContent implements IslandContent {
    private String title = "Chest";
    private long until;

    public void show(String title, long durationMs) {
        this.title = title == null || title.isBlank() ? "Chest" : title;
        this.until = System.currentTimeMillis() + Math.max(800L, durationMs);
    }

    @Override
    public int getPriority() {
        return 85;
    }

    @Override
    public boolean shouldDisplay() {
        return System.currentTimeMillis() < until;
    }

    @Override
    public float getWidth() {
        return Math.max(220.0f, IslandManager.textWidth(title) + 34.0f);
    }

    @Override
    public float getHeight() {
        return 34.0f;
    }

    @Override
    public void render(float x, float y) {
        IslandManager.drawText(title, x + 14.0f, y + 11.0f, Color.WHITE, true);
    }
}
