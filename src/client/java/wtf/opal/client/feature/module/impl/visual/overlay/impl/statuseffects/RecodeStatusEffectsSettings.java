package wtf.opal.client.feature.module.impl.visual.overlay.impl.statuseffects;

import wtf.opal.client.feature.helper.impl.render.ScaleProperty;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;

public final class RecodeStatusEffectsSettings {

    private final BooleanProperty enabled;
    private final ScreenPositionProperty screenPosition;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;
    private final ScaleProperty scale;

    RecodeStatusEffectsSettings(final OverlayModule module) {
        this.enabled = new BooleanProperty("Enabled", true);
        // Default: right side, a bit above the hotbar area.
        this.screenPosition = new ScreenPositionProperty("Screen Position", 0.98F, 0.55F);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        this.scale = ScaleProperty.newNVGElement();

        module.addProperties(new GroupProperty("ReCode status effects", this.enabled, this.screenPosition, this.xOffset, this.yOffset, this.scale.get()));
    }

    public boolean isEnabled() {
        return enabled.getValue();
    }

    public ScreenPositionProperty getScreenPosition() {
        return screenPosition;
    }

    public float getXOffset() {
        return this.xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return this.yOffset.getValue().floatValue();
    }

    public float getScale() {
        return scale.getScale();
    }
}
