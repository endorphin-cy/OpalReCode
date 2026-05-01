package wtf.opal.client.feature.module.impl.visual.overlay.impl.compass;

import net.minecraft.client.gui.DrawContext;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.image.NVGImageRenderer;
import wtf.opal.client.renderer.repository.ImageRepository;

import static wtf.opal.client.Constants.mc;

public final class Compass2DElement implements IOverlayElement {

    private static final String TEXTURE_PATH = "textures/compass/pig.jpg";

    private final Compass2DSettings settings;

    public Compass2DElement(final OverlayModule module) {
        this.settings = new Compass2DSettings(module);
    }

    @Override
    public void render(final DrawContext context, final float delta, final boolean isBloom) {
        if (isBloom) {
            return;
        }

        final float scale = this.settings.getScale();
        final ScreenPositionProperty pos = this.settings.getScreenPosition();
        final float x = pos.getScaledX() + this.settings.getXOffset();
        final float y = pos.getScaledY() + this.settings.getYOffset();

        final float size = this.settings.getSize();

        pos.setWidth(size * scale);
        pos.setHeight(size * scale);

        final NVGImageRenderer image = ImageRepository.getImage(TEXTURE_PATH, 0);
        if (image == null) {
            return;
        }

        NVGRenderer.scale(scale, x, y, 0, 0, () -> {
            // Intentionally no background layer; user asked for only the image.
            image.drawImage(x, y, size, size);
        });
    }

    @Override
    public boolean isActive() {
        return this.settings.isEnabled() && !mc.getDebugHud().shouldShowDebugHud();
    }

    @Override
    public boolean isBloom() {
        return false;
    }
}

