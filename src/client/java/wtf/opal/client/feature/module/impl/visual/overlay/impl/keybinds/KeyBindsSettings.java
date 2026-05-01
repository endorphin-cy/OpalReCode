package wtf.opal.client.feature.module.impl.visual.overlay.impl.keybinds;

import wtf.opal.client.feature.helper.impl.render.ScaleProperty;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;

public final class KeyBindsSettings {

    private final BooleanProperty enabled;
    private final ScreenPositionProperty screenPosition;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;
    private final ScaleProperty scale;
    private final NumberProperty maxEntries;
    private final BooleanProperty onlyEnabled;

    KeyBindsSettings(final OverlayModule module) {
        this.enabled = new BooleanProperty("Enabled", true);
        this.screenPosition = new ScreenPositionProperty("Screen Position", 0.82F, 0.18F);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        this.scale = ScaleProperty.newNVGElement();
        this.maxEntries = new NumberProperty("Max entries", 10, 3, 30, 1);
        this.onlyEnabled = new BooleanProperty("Only enabled", false);

        module.addProperties(new GroupProperty(
                "KeyBinds",
                this.enabled,
                this.screenPosition,
                this.xOffset,
                this.yOffset,
                this.scale.get(),
                this.maxEntries,
                this.onlyEnabled
        ));
    }

    public boolean isEnabled() {
        return enabled.getValue();
    }

    public ScreenPositionProperty getScreenPosition() {
        return screenPosition;
    }

    public float getXOffset() {
        return xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return yOffset.getValue().floatValue();
    }

    public float getScale() {
        return scale.getScale();
    }

    public int getMaxEntries() {
        return maxEntries.getValue().intValue();
    }

    public boolean isOnlyEnabled() {
        return onlyEnabled.getValue();
    }
}

