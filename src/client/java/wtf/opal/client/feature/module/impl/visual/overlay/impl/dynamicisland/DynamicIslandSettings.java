package wtf.opal.client.feature.module.impl.visual.overlay.impl.dynamicisland;

import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;

public final class DynamicIslandSettings {

    private final BooleanProperty leftAligned;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;

    DynamicIslandSettings(final OverlayModule module) {
        this.leftAligned = new BooleanProperty("Left-aligned", false);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        module.addProperties(new GroupProperty("Dynamic island", this.leftAligned, this.xOffset, this.yOffset));
    }

    public boolean isLeftAligned() {
        return this.leftAligned.getValue();
    }

    public float getXOffset() {
        return this.xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return this.yOffset.getValue().floatValue();
    }
}
