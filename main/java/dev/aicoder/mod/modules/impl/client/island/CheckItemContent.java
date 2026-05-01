package dev.aicoder.mod.modules.impl.client.island;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Iterator;

public class CheckItemContent implements IslandContent {
    private final ArrayDeque<Entry> entries = new ArrayDeque<>();

    public void show(String playerName, String context, String itemName, long durationMs) {
        StringBuilder builder = new StringBuilder();
        builder.append(playerName == null || playerName.isBlank() ? "Player" : playerName);
        if (context != null && !context.isBlank()) {
            builder.append(" ").append(context);
        }
        builder.append(" has ").append(itemName == null || itemName.isBlank() ? "an item" : itemName);
        entries.addFirst(new Entry(builder.toString(), System.currentTimeMillis() + Math.max(1000L, durationMs)));
        while (entries.size() > 3) {
            entries.removeLast();
        }
    }

    @Override
    public int getPriority() {
        return 90;
    }

    @Override
    public boolean shouldDisplay() {
        prune();
        return !entries.isEmpty();
    }

    @Override
    public float getWidth() {
        prune();
        float max = IslandManager.SHELL_MIN_WIDTH;
        for (Entry entry : entries) {
            max = Math.max(max, IslandManager.textWidth(entry.message) + 88.0f);
        }
        return max;
    }

    @Override
    public float getHeight() {
        prune();
        return Math.max(IslandManager.SHELL_MIN_HEIGHT, entries.size() * IslandManager.CONTENT_ROW_HEIGHT + 16.0f);
    }

    @Override
    public void render(float x, float y) {
        prune();
        float rowY = y + 10.0f;
        for (Entry entry : entries) {
            IslandManager.drawModuleIcon(x + IslandManager.CONTENT_PADDING_X, rowY + 1.0f, 24.0f, IslandManager.getThemeColor());
            IslandManager.drawText("Item Detector", x + 46.0f, rowY, Color.WHITE, true);
            IslandManager.drawText(entry.message, x + 46.0f, rowY + 17.0f, new Color(215, 215, 215, 255), false);
            rowY += IslandManager.CONTENT_ROW_HEIGHT;
        }
    }

    private void prune() {
        long now = System.currentTimeMillis();
        Iterator<Entry> iterator = entries.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().until < now) {
                iterator.remove();
            }
        }
    }

    private record Entry(String message, long until) {
    }
}
