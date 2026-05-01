package dev.aicoder.mod.modules.impl.client.island;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Iterator;

public class ErrorMessageContent implements IslandContent {
    private static final int MAX_ENTRIES = 4;
    private final ArrayDeque<Entry> entries = new ArrayDeque<>();

    public void show(String message, long durationMs) {
        push("Error", message, durationMs, true);
    }

    public void showBindSuccess(String featureName, String keyName, long durationMs) {
        push("Bind", featureName + " -> " + keyName, durationMs, false);
    }

    public void pushCommandOutput(String message, long durationMs) {
        push("Command", message, durationMs, message != null && message.toLowerCase().contains("invalid"));
    }

    private void push(String title, String message, long durationMs, boolean error) {
        if (message == null || message.isBlank()) {
            return;
        }
        entries.addFirst(new Entry(title, message, error, System.currentTimeMillis() + Math.max(800L, durationMs)));
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    @Override
    public int getPriority() {
        return 150;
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
            max = Math.max(max, IslandManager.textWidth(entry.title + " " + entry.message) + 88.0f);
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
            Color accent = entry.error ? new Color(255, 110, 110, 255) : IslandManager.getThemeColor();
            if (entry.error) {
                IslandManager.drawCrossIcon(x + IslandManager.CONTENT_PADDING_X, rowY + 1.0f, 24.0f, accent);
            } else {
                IslandManager.drawCheckIcon(x + IslandManager.CONTENT_PADDING_X, rowY + 1.0f, 24.0f, accent);
            }
            IslandManager.drawText(entry.title, x + 46.0f, rowY, Color.WHITE, true);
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

    private record Entry(String title, String message, boolean error, long until) {
    }
}
