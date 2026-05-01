package dev.aicoder.mod.modules.impl.client.island;

import net.minecraft.client.MinecraftClient;

import java.awt.Color;

public class TickContent implements IslandContent {
    private static final MinecraftClient MC = MinecraftClient.getInstance();

    @Override
    public int getPriority() {
        return 60;
    }

    @Override
    public boolean shouldDisplay() {
        return MC.player != null && MC.getCurrentFps() < 50;
    }

    @Override
    public float getWidth() {
        return Math.max(IslandManager.SHELL_MIN_WIDTH, 178.0f);
    }

    @Override
    public float getHeight() {
        return 34.0f;
    }

    @Override
    public void render(float x, float y) {
        float iconX = x + 7.0f;
        float iconY = y + 6.0f;
        float textX = x + 22.0f;
        IslandManager.drawModuleIcon(iconX, iconY, 10.0f, new Color(255, 190, 90, 255));
        IslandManager.drawCompactTitle("Performance", textX, y + 6.0f, Color.WHITE);
        IslandManager.drawDefaultText(MC.getCurrentFps() + " fps", textX, y + 14.2f, new Color(235, 235, 235, 255));
        float progress = Math.min(1.0f, MC.getCurrentFps() / 120.0f);
        IslandManager.drawProgressBar(x + 7.0f, y + 23.5f, getWidth() - 14.0f, 3.2f, progress, new Color(255, 190, 90, 255));
    }
}
