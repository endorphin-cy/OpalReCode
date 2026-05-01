package wtf.opal.client.feature.module.impl.visual.overlay.impl.statuseffects;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.util.Window;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.MinecraftRenderer;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static wtf.opal.client.Constants.mc;

public final class RecodeStatusEffectsElement implements IOverlayElement {

    // Use a Chinese-capable font so effect names render correctly.
    private static final NVGTextRenderer NAME_FONT = FontRepository.getChineseFont();
    private static final NVGTextRenderer TIME_FONT = FontRepository.getChineseFont();

    private final RecodeStatusEffectsSettings settings;
    private final OverlayModule module;

    public RecodeStatusEffectsElement(final OverlayModule module) {
        this.module = module;
        this.settings = new RecodeStatusEffectsSettings(module);
    }

    public boolean isRecodeEnabled() {
        return this.settings.isEnabled();
    }

    @Override
    public void render(final DrawContext context, final float delta, final boolean isBloom) {
        if (mc.player == null) {
            return;
        }

        final float scale = this.settings.getScale();
        final ScreenPositionProperty pos = this.settings.getScreenPosition();
        final float xOffset = this.settings.getXOffset();
        final float yOffset = this.settings.getYOffset();

        final List<StatusEffectInstance> effects = mc.player.getActiveStatusEffects()
                .values()
                .stream()
                .sorted(Comparator.comparingDouble((StatusEffectInstance e) -> -getCardSortWidth(e)))
                .toList();

        if (effects.isEmpty()) {
            pos.setWidth(0);
            pos.setHeight(0);
            return;
        }

        // Card style (match screenshot: dark rounded rect + right colored bar).
        final float cardH = 22F;
        final float spacing = 6F;
        final float radius = 7.5F;

        final float padX = 8F;
        final float padY = 6F;

        final float iconSize = 14F;
        final float iconGap = 8F;

        final float nameSize = 9.0F;
        final float timeSize = 9.0F;
        final float nameH = NAME_FONT.getStringHeight("A", nameSize);
        final float timeH = TIME_FONT.getStringHeight("A", timeSize);
        final float textGap = 1.0F;
        final float textBlockH = nameH + textGap + timeH;

        final float barW = 4F;
        final float barPad = 5F;

        // Compute max width.
        float maxTextW = 0F;
        for (final StatusEffectInstance inst : effects) {
            final String name = getName(inst);
            final String time = getTime(inst);
            maxTextW = Math.max(maxTextW, Math.max(
                    NAME_FONT.getStringWidth(name, nameSize),
                    TIME_FONT.getStringWidth(time, timeSize)
            ));
        }

        final float cardW = padX + iconSize + iconGap + maxTextW + padX + barPad + barW + barPad;
        final float totalH = effects.size() * cardH + (effects.size() - 1) * spacing;

        final Window window = mc.getWindow();
        final float scaledW = window.getScaledWidth();
        final float scaledH = window.getScaledHeight();

        // IMPORTANT: set width/height before asking for scaled X so right-alignment doesn't lag a frame.
        pos.setWidth(cardW * scale);
        pos.setHeight(totalH * scale);

        // Anchor via ScreenPositionProperty (right-align supported by property).
        final float x = pos.getScaledX() + (xOffset / scale);
        final float y = pos.getScaledY() + (yOffset / scale);

        final int white = ColorHelper.getWhite(1);

        NVGRenderer.scale(scale, x, y, 0, 0, () -> {
            for (int i = 0; i < effects.size(); i++) {
                final StatusEffectInstance inst = effects.get(i);
                final RegistryEntry<StatusEffect> entry = inst.getEffectType();
                final StatusEffect effect = entry.value();

                final float cy = y + i * (cardH + spacing);

                final int effectColor = ColorUtility.applyOpacity(effect.getColor(), 255);
                final int textColor = ColorUtility.getHudTextColor(1.0F);

                // Background
                NVGRenderer.roundedRect(x, cy, cardW, cardH, radius, NVGRenderer.BLUR_PAINT);
                NVGRenderer.roundedRect(x, cy, cardW, cardH, radius, 0x80090909);

                // Right color bar
                NVGRenderer.roundedRect(
                        x + cardW - barPad - barW,
                        cy + barPad,
                        barW,
                        cardH - (barPad * 2F),
                        barW / 2F,
                        effectColor
                );

                if (isBloom) {
                    continue;
                }

                final String name = getName(inst);
                final String time = getTime(inst);

                final float textX = x + padX + iconSize + iconGap;
                final float textTop = cy + Math.max(0.0F, (cardH - textBlockH) * 0.5F);
                final float nameY = textTop;
                final float timeY = textTop + nameH + textGap;

                drawBold(NAME_FONT, name, textX, nameY, nameSize, textColor);
                drawBold(TIME_FONT, time, textX, timeY, timeSize, textColor);
            }
        });

        // Draw all icons in one queued pass, scaled consistently with NVG.
        if (!isBloom) {
            MinecraftRenderer.addToQueue(() -> {
                context.getMatrices().pushMatrix();
                context.getMatrices().translate(x, y);
                context.getMatrices().scale(scale, scale);

                for (int i = 0; i < effects.size(); i++) {
                    final StatusEffectInstance inst = effects.get(i);
                    final RegistryEntry<StatusEffect> entry = inst.getEffectType();

                    final float cy = i * (cardH + spacing);
                    final Identifier tex = InGameHud.getEffectTexture(entry);

                    context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, tex,
                            (int) padX,
                            (int) (cy + (cardH - iconSize) / 2F),
                            (int) iconSize,
                            (int) iconSize,
                            white
                    );
                }

                context.getMatrices().popMatrix();
            });
        }
    }

    private double getCardSortWidth(final StatusEffectInstance inst) {
        final float size = 9.0F;
        final String name = getName(inst);
        final String time = getTime(inst);
        return Math.max(NAME_FONT.getStringWidth(name, size), TIME_FONT.getStringWidth(time, size));
    }

    private String getName(final StatusEffectInstance inst) {
        final String base = I18n.translate(inst.getTranslationKey());
        final int amp = inst.getAmplifier();
        if (amp <= 0) {
            return base;
        }
        return base + " " + (amp + 1);
    }

    private String getTime(final StatusEffectInstance inst) {
        if (inst.isInfinite()) {
            return "**:**";
        }
        final int ticks = Math.max(0, inst.getDuration());
        final int totalSeconds = ticks / 20;
        final int minutes = totalSeconds / 60;
        final int seconds = totalSeconds % 60;
        final int hours = minutes / 60;
        final int remMinutes = minutes % 60;

        if (hours > 0) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", hours, remMinutes, seconds);
        }
        return String.format(Locale.ROOT, "%d:%02d", minutes, seconds);
    }

    @Override
    public boolean isActive() {
        return !mc.getDebugHud().shouldShowDebugHud() && this.settings.isEnabled();
    }

    @Override
    public boolean isBloom() {
        return true;
    }

    private void drawBold(final NVGTextRenderer font, final String text, final float x, final float y, final float size, final int color) {
        // Best-effort bold for CJK fonts: draw twice with a tiny x offset.
        font.drawString(text, x, y, size, color, false, org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT | org.lwjgl.nanovg.NanoVG.NVG_ALIGN_TOP);
        font.drawString(text, x + 0.55F, y, size, color, false, org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT | org.lwjgl.nanovg.NanoVG.NVG_ALIGN_TOP);
    }
}
