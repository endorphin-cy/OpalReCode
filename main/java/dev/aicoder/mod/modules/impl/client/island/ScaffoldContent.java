package dev.aicoder.mod.modules.impl.client.island;

import dev.aicoder.mod.modules.impl.movement.Scaffold;

import java.awt.Color;

public class ScaffoldContent implements IslandContent {
    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean shouldDisplay() {
        return IslandManager.isMovementModuleEnabled("Scaffold");
    }

    @Override
    public float getWidth() {
        return Math.max(IslandManager.SHELL_MIN_WIDTH, IslandManager.textWidth(getSubtitle()) + 86.0f);
    }

    @Override
    public float getHeight() {
        return 58.0f;
    }

    @Override
    public void render(float x, float y) {
        IslandManager.drawModuleIcon(x + IslandManager.CONTENT_PADDING_X, y + IslandManager.CONTENT_PADDING_Y, IslandManager.ICON_SIZE, IslandManager.getThemeColor());
        IslandManager.drawText("Scaffold", x + IslandManager.TEXT_OFFSET_X, y + IslandManager.TITLE_OFFSET_Y, Color.WHITE, true);
        IslandManager.drawText(getSubtitle(), x + IslandManager.TEXT_OFFSET_X, y + IslandManager.SUBTITLE_OFFSET_Y, new Color(210, 210, 210, 255), false);
        float progress = Math.min(1.0f, IslandManager.getBlockCount() / 256.0f);
        IslandManager.drawProgressBar(x + IslandManager.CONTENT_PADDING_X, y + IslandManager.PROGRESS_OFFSET_Y, getWidth() - IslandManager.CONTENT_PADDING_X * 2.0f, IslandManager.PROGRESS_HEIGHT, progress, IslandManager.getThemeColor());
    }

    private String getSubtitle() {
        return IslandManager.getBlockCount() + " placeable blocks";
    }
}
