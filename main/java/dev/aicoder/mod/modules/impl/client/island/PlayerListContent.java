package dev.aicoder.mod.modules.impl.client.island;

import net.minecraft.client.MinecraftClient;

import java.awt.Color;

public class PlayerListContent implements IslandContent {
    private static final MinecraftClient MC = MinecraftClient.getInstance();

    @Override
    public int getPriority() {
        return 40;
    }

    @Override
    public boolean shouldDisplay() {
        return false;
    }

    @Override
    public float getWidth() {
        return 220.0f;
    }

    @Override
    public float getHeight() {
        return 34.0f;
    }

    @Override
    public void render(float x, float y) {
        int players = MC.getNetworkHandler() != null ? MC.getNetworkHandler().getPlayerList().size() : 1;
        IslandManager.drawText("Players: " + players, x + 14.0f, y + 11.0f, Color.WHITE, true);
    }
}
