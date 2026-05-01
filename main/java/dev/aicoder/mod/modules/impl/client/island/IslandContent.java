package dev.aicoder.mod.modules.impl.client.island;

public interface IslandContent {
    int getPriority();

    boolean shouldDisplay();

    float getWidth();

    float getHeight();

    void render(float x, float y);
}
