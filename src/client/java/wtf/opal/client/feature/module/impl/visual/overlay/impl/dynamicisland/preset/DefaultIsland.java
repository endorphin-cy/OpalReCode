package wtf.opal.client.feature.module.impl.visual.overlay.impl.dynamicisland.preset;

import net.minecraft.client.gui.DrawContext;
import wtf.opal.client.feature.helper.impl.LocalDataWatch;
import wtf.opal.client.feature.module.impl.visual.overlay.impl.dynamicisland.IslandTrigger;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.image.NVGImageRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.repository.ImageRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;

import static wtf.opal.client.Constants.mc;

public class DefaultIsland implements IslandTrigger {
    private float width;

    @Override
    public void renderIsland(DrawContext context, float posX, float posY, float width, float height, float progress) {
        final NVGTextRenderer font = FontRepository.getFont("productsans-medium");

        // Requested layout: left FPS, center logo, right system time (like iOS Dynamic Island).
        final String fpsText = String.valueOf(mc.getCurrentFps());
        final String timeText = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));

        final float textSize = 8.5f;
        final float paddingX = 10.0f;
        final float fpsDotD = 7.0f;
        final float fpsDotGap = 6.0f;
        final float gap = 10.0f;
        final float logoSize = 12.0f;

        final float fpsW = font.getStringWidth(fpsText, textSize);
        final float timeW = font.getStringWidth(timeText, textSize);
        final float fpsBlockW = fpsDotD + fpsDotGap + fpsW;

        // Total width: pad + fps + gap + logo + gap + time + pad
        this.width = paddingX + fpsBlockW + gap + logoSize + gap + timeW + paddingX;

        final float cy = posY + (getIslandHeight() * 0.5f) + 0.25f;

        // Left FPS (dot + value), left-aligned and vertically centered.
        final float fpsStartX = posX + paddingX;
        final float dotX = fpsStartX;
        final float dotY = cy - fpsDotD * 0.5f;
        // soft backing
        NVGRenderer.roundedRect(dotX, dotY, fpsDotD, fpsDotD, fpsDotD * 0.5f, ColorUtility.applyOpacity(0xFF000000, 0.18f));
        // Use theme color so the island "tracks" Overlay theme.
        NVGRenderer.roundedRect(dotX + 1.25f, dotY + 1.25f, fpsDotD - 2.5f, fpsDotD - 2.5f, (fpsDotD - 2.5f) * 0.5f, ColorUtility.applyOpacity(ColorUtility.getClientTheme().first, 0.95f));
        font.drawString(
                fpsText,
                fpsStartX + fpsDotD + fpsDotGap,
                cy,
                textSize,
                ColorUtility.getHudMutedTextColor(0.92f),
                false,
                org.lwjgl.nanovg.NanoVG.NVG_ALIGN_LEFT | org.lwjgl.nanovg.NanoVG.NVG_ALIGN_MIDDLE
        );

        // Center logo
        final float logoX = posX + (this.width * 0.5f) - (logoSize * 0.5f);
        final float logoY = posY + (getIslandHeight() - logoSize) * 0.5f;
        final NVGImageRenderer icon = getAppropriateImage(mc.getWindow().getScaleFactor());
        if (icon != null) {
            // Draw as square to preserve aspect.
            icon.drawImage(logoX, logoY, logoSize, logoSize, ColorUtility.applyOpacity(0xFFFFFFFF, 0.90f));
        }

        // Right time
        font.drawString(timeText, posX + this.width - paddingX, cy, textSize, ColorUtility.getHudMutedTextColor(0.92f), false, org.lwjgl.nanovg.NanoVG.NVG_ALIGN_RIGHT | org.lwjgl.nanovg.NanoVG.NVG_ALIGN_MIDDLE);
    }

//    private NVGImageRenderer getAppropriateImage(double scaleFactor, boolean grayscale) {
//        final int size = scaleFactor > 2 ? 128 : 32;
//        final String suffix = grayscale ? "Gray Scaled Suffix" : "";
//
//        return ImageRepository.getImage(String.format("window-icons/icon_%dx%d%s.png", size, size, suffix));
//    }

    private NVGImageRenderer getAppropriateImage(double scaleFactor) {
        final int size = scaleFactor > 2 ? 128 : 32;

        return ImageRepository.getImage(String.format("window-icons/icon_%dx%d.png", size, size));
    }

    @Override
    public float getIslandWidth() {
        return width;
    }

    @Override
    public float getIslandHeight() {
        return 18;
    }

    @Override
    public int getIslandPriority() {
        return -5;
    }
}
