package dev.aicoder.asm.mixins;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Overlay;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.ColorHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(SplashOverlay.class)
public abstract class MixinSplashOverlay extends Overlay {
    @Unique
    private static final Identifier ENDORPHINS_STARTUP = Identifier.of("endorphins", "textures/startup/launch.png");

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private ResourceReload reload;

    @Shadow
    @Final
    private Consumer<Optional<Throwable>> exceptionHandler;

    @Shadow
    @Final
    private boolean reloading;

    @Shadow
    private float progress;

    @Shadow
    private long reloadCompleteTime;

    @Shadow
    private long reloadStartTime;

    /**
     * @author Codex
     * @reason Replace vanilla Mojang splash drawing with the Endorphins startup artwork while preserving reload timing.
     */
    @Overwrite
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        long now = Util.getMeasuringTimeMs();
        if (this.reloading && this.reloadStartTime == -1L) {
            this.reloadStartTime = now;
        }

        float completeFade = this.reloadCompleteTime > -1L ? (float) (now - this.reloadCompleteTime) / 1000.0f : -1.0f;
        float startFade = this.reloadStartTime > -1L ? (float) (now - this.reloadStartTime) / 500.0f : -1.0f;
        float imageAlpha;

        if (completeFade >= 1.0f) {
            Screen current = this.client.currentScreen;
            if (current != null) {
                current.render(context, 0, 0, delta);
            }
            int fadeAlpha = MathHelper.ceil((1.0f - MathHelper.clamp(completeFade - 1.0f, 0.0f, 1.0f)) * 255.0f);
            context.fill(RenderLayer.getGuiOverlay(), 0, 0, width, height, withAlpha(0xFFFFFF, fadeAlpha));
            imageAlpha = 1.0f - MathHelper.clamp(completeFade - 1.0f, 0.0f, 1.0f);
        } else if (this.reloading) {
            Screen current = this.client.currentScreen;
            if (current != null && startFade < 1.0f) {
                current.render(context, mouseX, mouseY, delta);
            }
            int fadeAlpha = MathHelper.ceil(MathHelper.clamp((double) startFade, 0.15d, 1.0d) * 255.0d);
            context.fill(RenderLayer.getGuiOverlay(), 0, 0, width, height, withAlpha(0xFFFFFF, fadeAlpha));
            imageAlpha = MathHelper.clamp(startFade, 0.0f, 1.0f);
        } else {
            context.fill(RenderLayer.getGuiOverlay(), 0, 0, width, height, 0xFFFFFFFF);
            imageAlpha = 1.0f;
        }

        context.setShaderColor(1.0f, 1.0f, 1.0f, imageAlpha);
        context.drawTexture(ENDORPHINS_STARTUP, 0, 0, 0, 0.0f, 0.0f, width, height, width, height);
        context.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        int barY = (int) (height * 0.8325d);
        float rawProgress = this.reload.getProgress();
        this.progress = MathHelper.clamp(this.progress * 0.95f + rawProgress * 0.050000012f, 0.0f, 1.0f);
        if (completeFade < 1.0f) {
            renderEndorphinsProgressBar(
                    context,
                    width / 2 - 140,
                    barY - 5,
                    width / 2 + 140,
                    barY + 5,
                    1.0f - MathHelper.clamp(completeFade, 0.0f, 1.0f)
            );
        }

        if (completeFade >= 2.0f) {
            this.client.setOverlay(null);
        }

        if (this.reloadCompleteTime == -1L && this.reload.isComplete() && (!this.reloading || startFade >= 2.0f)) {
            try {
                this.reload.throwException();
                this.exceptionHandler.accept(Optional.empty());
            } catch (Throwable throwable) {
                this.exceptionHandler.accept(Optional.of(throwable));
            }
            this.reloadCompleteTime = Util.getMeasuringTimeMs();
            if (this.client.currentScreen != null) {
                this.client.currentScreen.init(this.client, context.getScaledWindowWidth(), context.getScaledWindowHeight());
            }
        }
    }

    @Unique
    private void renderEndorphinsProgressBar(DrawContext context, int minX, int minY, int maxX, int maxY, float alpha) {
        int trackAlpha = Math.round(alpha * 110.0f);
        int fillAlpha = Math.round(alpha * 220.0f);
        int borderAlpha = Math.round(alpha * 160.0f);
        int trackColor = ColorHelper.Argb.getArgb(trackAlpha, 255, 255, 255);
        int fillColor = ColorHelper.Argb.getArgb(fillAlpha, 12, 12, 12);
        int borderColor = ColorHelper.Argb.getArgb(borderAlpha, 35, 35, 35);
        int fillMaxX = minX + MathHelper.ceil((maxX - minX - 4) * this.progress) + 2;

        context.fill(minX, minY, maxX, maxY, borderColor);
        context.fill(minX + 1, minY + 1, maxX - 1, maxY - 1, trackColor);
        context.fill(minX + 2, minY + 2, Math.min(fillMaxX, maxX - 2), maxY - 2, fillColor);
    }

    @Unique
    private static int withAlpha(int rgb, int alpha) {
        return rgb & 0xFFFFFF | alpha << 24;
    }
}
