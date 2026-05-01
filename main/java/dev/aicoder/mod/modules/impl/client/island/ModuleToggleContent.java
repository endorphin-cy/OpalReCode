package dev.aicoder.mod.modules.impl.client.island;

import dev.aicoder.api.utils.skia.Skia;
import dev.aicoder.api.utils.skia.font.Fonts;
import dev.aicoder.mod.modules.Module;
import io.github.humbleui.skija.Font;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Iterator;

public class ModuleToggleContent {
    private static final float SCALE = 0.5f;
    private static final long DISPLAY_MS = 3000L;
    private static final long DISMISS_DURATION_MS = 260L;
    private static final int MAX_ENTRIES = 3;

    private static final float CARD_WIDTH = 300.0f * SCALE;
    private static final float CARD_HEIGHT = 60.0f * SCALE;
    private static final float CARD_RADIUS = 5.0f * SCALE;
    private static final float CARD_PADDING = 10.0f * SCALE;
    private static final float STACK_SPACING = 10.0f * SCALE;
    private static final float EDGE_MARGIN = 20.0f * SCALE;

    private static final float ICON_SIZE = 40.0f * SCALE;
    private static final float TEXT_X = CARD_PADDING + ICON_SIZE + 10.0f * SCALE;
    private static final float TITLE_Y = 9.0f * SCALE;
    private static final float MESSAGE_Y = 29.0f * SCALE;

    private static final float TRACK_WIDTH = 18.0f * SCALE;
    private static final float TRACK_HEIGHT = 2.15214f * SCALE;
    private static final float TRACK_RADIUS = 1.07607f * SCALE;
    private static final float KNOB_SIZE = 10.0f * SCALE;
    private static final float ENTER_OFFSET_Y = 30.0f * SCALE;
    private static final float EXIT_OFFSET_X = 34.0f * SCALE;
    private static final float PROGRESS_HEIGHT = 3.0f * SCALE;

    private static final float TITLE_SIZE = 14.0f * SCALE;
    private static final float MESSAGE_SIZE = 12.0f * SCALE;

    private static final Color CARD_BACKGROUND = new Color(0, 0, 0, 173);
    private static final Color TITLE_COLOR = Color.WHITE;
    private static final Color MESSAGE_COLOR = new Color(203, 209, 227, 255);
    private static final Color TRACK_COLOR = Color.WHITE;
    private static final Color KNOB_COLOR = Color.WHITE;
    private static final Color ENABLED_COLOR = new Color(77, 172, 104, 255);
    private static final Color DISABLED_COLOR = new Color(252, 65, 48, 255);
    private static final Color PROGRESS_TRACK_COLOR = new Color(255, 255, 255, 34);

    private final ArrayDeque<Entry> entries = new ArrayDeque<>();

    public void onModuleToggled(Module module, boolean enabled) {
        if (module == null) {
            return;
        }
        onModuleToggled(module.getDisplayName(), enabled);
    }

    public void onModuleToggled(String moduleName, boolean enabled) {
        if (moduleName == null || moduleName.isBlank()) {
            return;
        }

        String normalizedName = moduleName.trim();
        long now = System.currentTimeMillis();
        long until = now + DISPLAY_MS;

        Entry existing = null;
        for (Entry entry : entries) {
            if (entry.moduleName.equalsIgnoreCase(normalizedName)) {
                existing = entry;
                break;
            }
        }

        if (existing != null) {
            entries.remove(existing);
            existing.refresh(enabled, now, until);
            entries.addFirst(existing);
        } else {
            entries.addFirst(new Entry(normalizedName, enabled, now, until));
        }

        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    public void renderOverlay(float screenWidth, float screenHeight) {
        if (entries.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        updateEntries(screenWidth, screenHeight, now);
        if (entries.isEmpty()) {
            return;
        }

        Entry[] snapshot = entries.toArray(new Entry[0]);
        for (int i = snapshot.length - 1; i >= 0; i--) {
            drawEntry(snapshot[i], now);
        }
    }

    private void updateEntries(float screenWidth, float screenHeight, long now) {
        float baseX = screenWidth - EDGE_MARGIN - CARD_WIDTH;
        float baseY = screenHeight - EDGE_MARGIN - CARD_HEIGHT;
        int stackIndex = 0;

        for (Entry entry : entries) {
            if (!entry.dismissing && now >= entry.until) {
                entry.startDismiss();
            }

            if (entry.dismissing) {
                entry.targetX = baseX + EXIT_OFFSET_X;
                entry.targetY = entry.currentY;
                entry.targetAlpha = 0.0f;
                continue;
            }

            entry.targetX = baseX;
            entry.targetY = baseY - stackIndex * (CARD_HEIGHT + STACK_SPACING);
            entry.targetAlpha = 1.0f;

            if (!entry.initialized) {
                entry.currentX = baseX;
                entry.currentY = screenHeight + ENTER_OFFSET_Y;
                entry.currentAlpha = 0.0f;
                entry.initialized = true;
            }

            stackIndex++;
        }

        Iterator<Entry> iterator = entries.iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            float moveFactor = entry.dismissing ? 0.28f : 0.22f;
            float alphaFactor = entry.dismissing ? 0.26f : 0.20f;
            entry.currentX = IslandManager.approach(entry.currentX, entry.targetX, moveFactor);
            entry.currentY = IslandManager.approach(entry.currentY, entry.targetY, 0.22f);
            entry.currentAlpha = IslandManager.approach(entry.currentAlpha, entry.targetAlpha, alphaFactor);

            if (entry.dismissing && now - entry.dismissStartedAt >= DISMISS_DURATION_MS) {
                iterator.remove();
            }
        }
    }

    private void drawEntry(Entry entry, long now) {
        if (entry.currentAlpha <= 0.01f) {
            return;
        }

        Font titleFont = Fonts.getProductSansMedium(TITLE_SIZE);
        Font messageFont = Fonts.getMiSans(MESSAGE_SIZE);
        float x = entry.currentX;
        float y = entry.currentY;
        float alpha = clamp(entry.currentAlpha);

        Skia.drawRoundedRect(x, y, CARD_WIDTH, CARD_HEIGHT, CARD_RADIUS, withAlpha(CARD_BACKGROUND, alpha));

        float iconX = x + CARD_PADDING;
        float iconY = y + CARD_PADDING;
        drawToggle(iconX, iconY, entry.enabled, alpha, entry.getToggleProgress());

        String title = entry.enabled ? "Enabled" : "Disabled";
        String message = Skia.getLimitText(entry.moduleName, messageFont, CARD_WIDTH - TEXT_X - CARD_PADDING);

        Skia.drawText(title, x + TEXT_X, y + TITLE_Y, withAlpha(TITLE_COLOR, alpha), titleFont);
        Skia.drawText(message, x + TEXT_X, y + MESSAGE_Y, withAlpha(MESSAGE_COLOR, alpha), messageFont);

        drawLifetimeBar(x, y, alpha, entry.enabled ? ENABLED_COLOR : DISABLED_COLOR, entry.getLifetimeProgress(now));
    }

    private void drawToggle(float x, float y, boolean enabled, float alpha, float progress) {
        Color accent = enabled ? ENABLED_COLOR : DISABLED_COLOR;
        Skia.drawRoundedRect(x, y, ICON_SIZE, ICON_SIZE, 4.0f * SCALE, withAlpha(accent, alpha));

        float trackX = x + (ICON_SIZE - TRACK_WIDTH) * 0.5f;
        float trackY = y + (ICON_SIZE - TRACK_HEIGHT) * 0.5f;
        Skia.drawRoundedRect(trackX, trackY, TRACK_WIDTH, TRACK_HEIGHT, TRACK_RADIUS, withAlpha(TRACK_COLOR, alpha));

        float centerX = x + ICON_SIZE * (0.38f + 0.24f * clamp(progress));
        float knobX = centerX - KNOB_SIZE * 0.5f;
        float knobY = y + (ICON_SIZE - KNOB_SIZE) * 0.5f;
        Skia.drawRoundedRect(knobX, knobY, KNOB_SIZE, KNOB_SIZE, KNOB_SIZE * 0.5f, withAlpha(KNOB_COLOR, alpha));
    }

    private void drawLifetimeBar(float x, float y, float alpha, Color accent, float progress) {
        float clampedProgress = clamp(progress);
        float barY = y + CARD_HEIGHT - PROGRESS_HEIGHT;
        float radius = Math.min(PROGRESS_HEIGHT, CARD_RADIUS);

        Skia.drawRoundedRect(x, barY, CARD_WIDTH, PROGRESS_HEIGHT, radius, withAlpha(PROGRESS_TRACK_COLOR, alpha));
        if (clampedProgress > 0.0f) {
            Skia.drawRoundedRect(x, barY, CARD_WIDTH * clampedProgress, PROGRESS_HEIGHT, radius, withAlpha(accent, alpha));
        }
    }

    private static Color withAlpha(Color color, float alphaFactor) {
        int alpha = Math.max(0, Math.min(255, Math.round(color.getAlpha() * clamp(alphaFactor))));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static final class Entry {
        private final String moduleName;
        private boolean enabled;
        private long createdAt;
        private long until;
        private boolean dismissing;
        private long dismissStartedAt;
        private boolean initialized;
        private float currentX;
        private float currentY;
        private float targetX;
        private float targetY;
        private float currentAlpha;
        private float targetAlpha;
        private float progress;
        private float targetProgress;

        private Entry(String moduleName, boolean enabled, long createdAt, long until) {
            this.moduleName = moduleName;
            refresh(enabled, createdAt, until);
            this.progress = 1.0f - this.targetProgress;
        }

        private void refresh(boolean enabled, long createdAt, long until) {
            this.enabled = enabled;
            this.createdAt = createdAt;
            this.until = until;
            this.dismissing = false;
            this.dismissStartedAt = 0L;
            this.targetAlpha = 1.0f;
            this.targetProgress = enabled ? 1.0f : 0.0f;
        }

        private void startDismiss() {
            this.dismissing = true;
            this.dismissStartedAt = System.currentTimeMillis();
        }

        private float getToggleProgress() {
            this.progress = IslandManager.approach(this.progress, this.targetProgress, 0.22f);
            return this.progress;
        }

        private float getLifetimeProgress(long now) {
            long totalLifetime = DISPLAY_MS + DISMISS_DURATION_MS;
            if (totalLifetime <= 0L) {
                return 0.0f;
            }
            return 1.0f - Math.min(1.0f, (now - this.createdAt) / (float) totalLifetime);
        }
    }
}
