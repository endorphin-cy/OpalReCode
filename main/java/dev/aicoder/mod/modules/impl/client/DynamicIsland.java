package dev.aicoder.mod.modules.impl.client;

import dev.aicoder.Endorphins;
import dev.aicoder.api.utils.skia.context.SkiaContext;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.impl.client.island.IslandManager;
import dev.aicoder.mod.modules.settings.impl.ColorSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.DrawContext;

import java.awt.Color;

public class DynamicIsland extends Module {
    public static DynamicIsland INSTANCE;

    public final SliderSetting xOffset = this.add(new SliderSetting("XOffset", 0, -1000, 1000));
    public final SliderSetting yOffset = this.add(new SliderSetting("YOffset", 0, -200, 200));
    public final ColorSetting themeColor = this.add(new ColorSetting("ThemeColor", new Color(95, 155, 255, 255)));
    public final ColorSetting glowColor = this.add(new ColorSetting("GlowColor", new Color(95, 155, 255, 110)));
    public final ColorSetting buttonColor = this.add(new ColorSetting("ButtonColor", new Color(35, 35, 35, 220)));
    public final ColorSetting textColor = this.add(new ColorSetting("TextColor", new Color(255, 255, 255, 255)));

    private final IslandManager islandManager = new IslandManager();

    public DynamicIsland() {
        super("DynamicIsland", Module.Category.Client);
        setChinese("动态岛");
        INSTANCE = this;
    }

    public static void startAnimation(String moduleName, boolean enabled) {
        if (INSTANCE == null || moduleName == null || moduleName.isBlank()) {
            return;
        }
        INSTANCE.islandManager.getModuleToggleContent().onModuleToggled(moduleName.trim(), enabled);
    }

    public static void startAnimation(String message) {
        if (INSTANCE == null || message == null || message.isBlank()) {
            return;
        }
        String normalized = message.trim();
        boolean enabled = !normalized.endsWith(" Closed");
        String moduleName = enabled ? normalized : normalized.substring(0, normalized.length() - " Closed".length()).trim();
        if (!moduleName.isBlank()) {
            INSTANCE.islandManager.getModuleToggleContent().onModuleToggled(moduleName, enabled);
        }
    }

    public static void startMusicAnimation(String message, boolean enabled) {
        if (INSTANCE == null || message == null || message.isBlank()) {
            return;
        }
        INSTANCE.islandManager.getMusicAnimationContent().show(message, enabled, 1600L);
    }

    public static boolean handleGlobalKey(int key, boolean pressed) {
        return pressed && INSTANCE != null && INSTANCE.isOn() && INSTANCE.islandManager.onKeyPressed(key);
    }

    @Override
    public void onRender2D(DrawContext context, float tickDelta) {
        if (mc.player == null || mc.world == null) {
            return;
        }
        if (!islandManager.updateLayout()) {
            return;
        }
        islandManager.renderShell(context);
        try {
            SkiaContext.createSurface(mc.getWindow().getFramebufferWidth(), mc.getWindow().getFramebufferHeight());
            SkiaContext.draw(canvas -> {
                float scale = (float) mc.getWindow().getScaleFactor();
                canvas.save();
                canvas.scale(scale, scale);
                islandManager.renderContent();
                islandManager.renderModuleNotifications();
                canvas.restore();
            });
        } catch (Throwable ignored) {
        }
    }
}
