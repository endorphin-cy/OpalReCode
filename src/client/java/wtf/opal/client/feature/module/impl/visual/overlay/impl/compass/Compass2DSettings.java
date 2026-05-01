package wtf.opal.client.feature.module.impl.visual.overlay.impl.compass;

import wtf.opal.client.feature.helper.impl.render.ScaleProperty;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;

public final class Compass2DSettings {

    private final BooleanProperty enabled;
    private final ScreenPositionProperty screenPosition;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;
    private final ScaleProperty scale;
    private final NumberProperty size;

    Compass2DSettings(final OverlayModule module) {
        this.enabled = new BooleanProperty("Enabled", true);
        this.screenPosition = new ScreenPositionProperty("Screen Position", 0.02F, 0.34F);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        this.scale = ScaleProperty.newNVGElement();
        this.size = new NumberProperty("Size", 64, 16, 256, 1);

        module.addProperties(new GroupProperty(
                "2D compass",
                this.enabled,
                this.screenPosition,
                this.xOffset,
                this.yOffset,
                this.scale.get(),
                this.size
        ));
    }

    public boolean isEnabled() {
        return this.enabled.getValue();
    }

    public ScreenPositionProperty getScreenPosition() {
        return this.screenPosition;
    }

    public float getXOffset() {
        return this.xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return this.yOffset.getValue().floatValue();
    }

    public float getScale() {
        return this.scale.getScale();
    }

    public float getSize() {
        return this.size.getValue().floatValue();
    }
}

