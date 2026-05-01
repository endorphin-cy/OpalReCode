package wtf.opal.client.feature.module.impl.visual.overlay.impl.modulelist;

import com.ibm.icu.impl.Pair;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.NotNull;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;
import wtf.opal.utility.render.animation.Animation;
import wtf.opal.utility.render.animation.Easing;

import java.awt.*;

import static wtf.opal.client.Constants.mc;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_CENTER;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT;
import static org.lwjgl.nanovg.NanoVG.NVG_ALIGN_MIDDLE;

public final class ModuleElement implements Comparable<ModuleElement> {

    private Animation xAnimation, yAnimation, heightAnimation;

    private static final NVGTextRenderer ICON_FONT = FontRepository.getFont("materialicons-regular");
    private final ToggledSettings settings;
    private final Module module;

    private static final float ITEM_H = 20.0F;
    private static final float CIRCLE_SIZE = 20.0F;
    private static final float GAP = 5.0F;
    private static final float PILL_PAD_X = 8.0F;
    // User requested smaller rounding on ModuleList items.
    private static final float PILL_RADIUS = 5.0F;
    private static final float CIRCLE_RADIUS = 5.0F;
    private static final float TEXT_SIZE = 8.0F;
    private static final float ICON_SIZE = 11.0F;

    private static final int BG_COLOR = 0xB0101010;

    public ModuleElement(ToggledSettings settings, Module module) {
        this.settings = settings;
        this.module = module;
    }

    public void render(final int index, final boolean isBloom) {
        this.xAnimation.run(this.posX);
        this.yAnimation.run(this.posY);
        this.heightAnimation.run(this.module.isEnabled() ? 1 : 0);

        final float scale = this.settings.getScale();
        final float offsetX = this.settings.getXOffset();
        final float offsetY = this.settings.getYOffset();
        final int scaledWidth = mc.getWindow().getScaledWidth();
        final float posX = this.xAnimation.getValue() + scaledWidth;
        final float posY = this.yAnimation.getValue();

        final String icon = this.module.getCategory().getIcon();

        final float left = posX + offsetX;
        final float top = posY + offsetY;

        final float pillW = this.pillWidth;
        final float totalW = CIRCLE_SIZE + GAP + pillW;

        // Blur pass must be in screen space (scaled around the right edge).
        final float scaledLeft = (left - scaledWidth) * scale + scaledWidth;
        final float scaledTop = top * scale;

        NVGRenderer.roundedRect(scaledLeft, scaledTop, CIRCLE_SIZE * scale, ITEM_H * scale, CIRCLE_RADIUS * scale, NVGRenderer.BLUR_PAINT);
        NVGRenderer.roundedRect(scaledLeft + (CIRCLE_SIZE + GAP) * scale, scaledTop, pillW * scale, ITEM_H * scale, PILL_RADIUS * scale, NVGRenderer.BLUR_PAINT);

        NVGRenderer.scale(
                scale,
                scaledWidth,
                0,
                0,
                0,
                () -> {
                    // Circle + pill backgrounds
                    NVGRenderer.roundedRect(left, top, CIRCLE_SIZE, ITEM_H, CIRCLE_RADIUS, BG_COLOR);
                    NVGRenderer.roundedRect(left + CIRCLE_SIZE + GAP, top, pillW, ITEM_H, PILL_RADIUS, BG_COLOR);

                    if (isBloom) {
                        return;
                    }

                    // Icon centered in circle
                    ICON_FONT.drawString(
                            icon,
                            left + CIRCLE_SIZE * 0.5F,
                            top + ITEM_H * 0.5F + 0.25F,
                            ICON_SIZE,
                            ColorUtility.getHudMutedTextColor(0.92F),
                            false,
                            NVG_ALIGN_CENTER | NVG_ALIGN_MIDDLE
                    );

                    // Text centered vertically inside pill
                    FONT.drawString(
                            this.text,
                            left + CIRCLE_SIZE + GAP + PILL_PAD_X,
                            top + ITEM_H * 0.5F + 0.2F,
                            TEXT_SIZE,
                            ColorUtility.getHudMutedTextColor(0.92F),
                            false,
                            NVG_ALIGN_LEFT | NVG_ALIGN_MIDDLE
                    );
                }
        );
    }

    private static final NVGTextRenderer FONT = FontRepository.getFont("productsans-medium");
    public static final float OFFSET = ITEM_H + 5.0F;

    private String text;
    private float pillWidth;
    private float width;
    private float posX, posY;
    private boolean visible, disabled;

    public void tick(int index, boolean visible) {
        this.updateText();
        this.updateVisibility();
        this.updatePosition(index, visible);
    }

    private void updateText() {
        final String name = this.module.getName();
        final String suffix = this.module.getSuffix();
        if (suffix == null || !this.settings.isShowSuffix()) {
            this.text = name;
        } else {
            this.text = name + " " + Formatting.GRAY + suffix; // TODO color suffix gray
        }
        if (this.settings.isLowercase()) {
            this.text = this.text.toLowerCase();
        }
        this.pillWidth = FONT.getStringWidth(this.text, TEXT_SIZE) + (PILL_PAD_X * 2.0F);
        this.width = CIRCLE_SIZE + GAP + this.pillWidth;
    }

    private void updateVisibility() {
        if (!this.isModuleVisible()) {
            if (this.visible) {
                if (this.xAnimation != null && this.xAnimation.isFinished() && this.disabled) {
                    this.xAnimation = null;
                    this.yAnimation = null;
                    this.heightAnimation = null;
                    this.visible = false;
                    return;
                }
                this.disabled = true;
            }
        } else {
            this.disabled = false;
        }
    }

    private void updatePosition(int index, boolean visible) {
        if (this.disabled) {
            this.posX = 8.F;
        } else {
            this.posX = -this.width;
        }

        if (visible) {
            this.visible = true;

            this.posY = index * OFFSET;

            if (this.xAnimation == null) {
                this.xAnimation = new Animation(Easing.EASE_OUT_EXPO, 400);
                this.xAnimation.setValue(8.F);
            }
            if (this.yAnimation == null) {
                this.yAnimation = new Animation(Easing.EASE_OUT_EXPO, 600);
                this.yAnimation.setValue(this.posY);
            }
            if (this.heightAnimation == null) {
                this.heightAnimation = new Animation(Easing.EASE_IN_OUT_CUBIC, 200);
            }
        }
    }

    public boolean isModuleVisible() {
        return this.module.isVisible() && this.module.isEnabled() && this.settings.getVisibleCategories().getProperty(this.module.getCategory().getName()).getValue();
    }

    public boolean isVisible() {
        return this.visible;
    }

    public Animation getHeightAnimation() {
        return heightAnimation;
    }

    @Override
    public int compareTo(@NotNull ModuleElement o) {
        return Float.compare(o.width, this.width);
    }

    public Module getModule() {
        return this.module;
    }

}
