package wtf.opal.client.feature.module.impl.visual.overlay.impl.dynamicisland;

import net.minecraft.client.gui.DrawContext;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_TOP;
import static wtf.opal.client.Constants.VG;

public final class MusicIslandToast implements IslandTrigger, ExpiringIslandTrigger {

    private static final MusicIslandToast INSTANCE = new MusicIslandToast();
    private static final NVGTextRenderer TITLE_FONT = FontRepository.getChineseFont();
    private static final NVGTextRenderer BODY_FONT = FontRepository.getChineseFont();

    public static MusicIslandToast getInstance() {
        return INSTANCE;
    }

    private final AtomicBoolean registered = new AtomicBoolean();
    private volatile String message = "Music";
    private volatile boolean enabled;
    private volatile long untilMs;

    private MusicIslandToast() {
    }

    public void show(final String message, final boolean enabled, final long durationMs) {
        this.message = message == null || message.isBlank() ? "Music" : message.trim();
        this.enabled = enabled;
        this.untilMs = System.currentTimeMillis() + Math.max(900L, durationMs);

        if (this.registered.compareAndSet(false, true)) {
            DynamicIslandElement.addTrigger(this);
        }
    }

    public void hide() {
        this.untilMs = 0L;
        if (this.registered.compareAndSet(true, false)) {
            DynamicIslandElement.removeTrigger(this);
        }
    }

    @Override
    public boolean isExpired() {
        return System.currentTimeMillis() > this.untilMs;
    }

    @Override
    public void renderIsland(final DrawContext context, final float posX, final float posY, final float width, final float height, final float progress) {
        if (this.isExpired()) {
            this.hide();
            return;
        }

        final float titleSize = 11.0F;
        final float bodySize = 7.5F;
        final float padding = 10.0F;
        final float iconSize = 16.0F;
        final float titleX = posX + 27.0F;
        final float titleY = posY + 7.0F;
        final float bodyY = posY + 17.5F;

        final int accent = this.enabled ? 0xFF8E5BFF : 0xFFE06B6B;
        final String prefix = this.enabled ? "Playing" : "Music";

        NVGRenderer.roundedRect(posX + 3.0F, posY + 3.0F, width - 6.0F, height - 6.0F, 13.0F, 0x18000000);

        NVGRenderer.roundedRect(posX + padding, posY + (height - iconSize) * 0.5F, iconSize, iconSize, 5.0F, ColorUtility.applyOpacity(accent, 76));
        TITLE_FONT.drawString(prefix, titleX, titleY, titleSize, ColorUtility.getHudTextColor(1.0F), false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
        BODY_FONT.drawString(this.message, titleX, bodyY, bodySize, ColorUtility.getHudMutedTextColor(0.95F), false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);

        NVGRenderer.roundedRect(posX + width - 7.0F, posY + 7.0F, 3.0F, height - 14.0F, 2.0F, accent);
    }

    @Override
    public float getIslandWidth() {
        final float titleSize = 11.0F;
        final float bodySize = 7.5F;
        final float textWidth = Math.max(
                TITLE_FONT.getStringWidth("Playing", titleSize),
                BODY_FONT.getStringWidth(this.message, bodySize)
        );
        return Math.max(176.0F, textWidth + 62.0F);
    }

    @Override
    public float getIslandHeight() {
        return 28.0F;
    }

    @Override
    public int getIslandPriority() {
        return 100;
    }
}
