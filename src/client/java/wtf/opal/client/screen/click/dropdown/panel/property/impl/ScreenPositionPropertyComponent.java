package wtf.opal.client.screen.click.dropdown.panel.property.impl;

import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.client.screen.click.dropdown.panel.property.PropertyPanel;
import wtf.opal.utility.misc.HoverUtility;
import wtf.opal.utility.player.PlayerUtility;
import wtf.opal.utility.render.ColorUtility;

public final class ScreenPositionPropertyComponent extends PropertyPanel<ScreenPositionProperty> {

    private static final NVGTextRenderer FONT = FontRepository.getFont("productsans-medium");

    public ScreenPositionPropertyComponent(final ScreenPositionProperty property) {
        super(property);
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        setHeight(30);
        super.render(context, mouseX, mouseY, delta);

        final ScreenPositionProperty property = getProperty();
        if (property.getWidth() <= 0.0F || property.getHeight() <= 0.0F) {
            property.setWidth(120.0F);
            property.setHeight(30.0F);
        }

        final float previewW = 34.0F;
        final float previewH = 18.0F;
        final float previewX = x + width - previewW - 6.0F;
        final float previewY = y + 6.0F;

        FONT.drawString(property.getName(), x + 5.0F, y + 9.0F, 7.0F, -1);

        final String valueText = formatPercent(property.getRelativeX()) + ", " + formatPercent(property.getRelativeY());
        FONT.drawString(valueText, x + 5.0F, y + 19.0F, 5.5F, ColorUtility.applyOpacity(-1, 0.72F));

        NVGRenderer.roundedRectOutline(previewX, previewY, previewW, previewH, 4.0F, 1.0F, ColorUtility.applyOpacity(0xFFFFFFFF, 0.18F));
        NVGRenderer.roundedRect(previewX, previewY, previewW, previewH, 4.0F, ColorUtility.applyOpacity(0xFF000000, 0.20F));

        final float dotX = previewX + (previewW * property.getRelativeX()) - 2.0F;
        final float dotY = previewY + (previewH * property.getRelativeY()) - 2.0F;
        NVGRenderer.roundedRect(dotX, dotY, 4.0F, 4.0F, 2.0F, ColorUtility.getClientTheme().first);
        NVGRenderer.roundedRectOutline(dotX - 1.0F, dotY - 1.0F, 6.0F, 6.0F, 3.0F, 1.0F, ColorUtility.applyOpacity(0xFFFFFFFF, 0.25F));

        if (property.isDragging() && mouseX != -1) {
            property.setRelativeX((float) mouseX - property.getStartX());
            property.setRelativeY((float) mouseY - property.getStartY());
            if (!PlayerUtility.isKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT)) {
                property.snapToGrid();
            }
        }

        if (HoverUtility.isHovering(x, y, width, height, mouseX, mouseY) && mouseX != -1) {
            NVGRenderer.roundedRectOutline(x + 1.0F, y + 1.0F, width - 2.0F, height - 2.0F, 4.0F, 1.0F, ColorUtility.applyOpacity(ColorUtility.getClientTheme().first, 0.35F));
        }
    }

    @Override
    public void mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button != 0) {
            return;
        }

        final float previewW = 34.0F;
        final float previewH = 18.0F;
        final float previewX = x + width - previewW - 6.0F;
        final float previewY = y + 6.0F;

        if (HoverUtility.isHovering(x, y, width, height, mouseX, mouseY)
                || HoverUtility.isHovering(previewX, previewY, previewW, previewH, mouseX, mouseY)) {
            final ScreenPositionProperty property = getProperty();
            property.setStartX((float) mouseX - property.getScaledX());
            property.setStartY((float) mouseY - property.getScaledY());
            property.setDragging(true);
        }
    }

    @Override
    public void mouseReleased(final double mouseX, final double mouseY, final int button) {
        if (button != 0) {
            return;
        }

        final ScreenPositionProperty property = getProperty();
        if (property.isDragging()) {
            property.setDragging(false);
            if (!PlayerUtility.isKeyPressed(GLFW.GLFW_KEY_LEFT_SHIFT)) {
                property.snapToGrid();
            }
        }
    }

    @Override
    public void close() {
        getProperty().setDragging(false);
    }

    private static String formatPercent(final float value) {
        return String.format("%.0f%%", Math.max(0.0F, Math.min(100.0F, value * 100.0F)));
    }
}
