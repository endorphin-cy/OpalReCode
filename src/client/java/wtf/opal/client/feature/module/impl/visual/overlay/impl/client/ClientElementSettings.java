package wtf.opal.client.feature.module.impl.visual.overlay.impl.client;

import wtf.opal.client.feature.helper.impl.render.ScaleProperty;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.bool.MultipleBooleanProperty;

public final class ClientElementSettings {

    private final ScaleProperty scale;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;
    private final MultipleBooleanProperty options;
    private final BooleanProperty lowercase;

    ClientElementSettings(final OverlayModule module) {
        this.scale = ScaleProperty.newNVGElement();
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        this.options = new MultipleBooleanProperty("Options",
                new BooleanProperty("Status effects", true),
                new BooleanProperty("FPS", true),
                new BooleanProperty("BPS", true),
                new BooleanProperty("XYZ", false)
        );
        this.lowercase = new BooleanProperty("Lowercase", true);
        module.addProperties(new GroupProperty("Client elements", scale.get(), xOffset, yOffset, options, lowercase));
    }

    public float getScale() {
        return scale.getScale();
    }

    public float getXOffset() {
        return this.xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return this.yOffset.getValue().floatValue();
    }

    public MultipleBooleanProperty getOptions() {
        return options;
    }

    public boolean isLowercase() {
        return lowercase.getValue();
    }

}
