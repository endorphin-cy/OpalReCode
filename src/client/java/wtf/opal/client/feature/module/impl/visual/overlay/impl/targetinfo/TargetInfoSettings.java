package wtf.opal.client.feature.module.impl.visual.overlay.impl.targetinfo;

import wtf.opal.client.feature.helper.impl.render.ScaleProperty;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;

public final class TargetInfoSettings {

    private final BooleanProperty enabled;
    private final BooleanProperty followTarget;
    private final BooleanProperty showHealthBar;
    private final BooleanProperty showTotems;
    private final BooleanProperty showDistance;
    private final ScreenPositionProperty screenPosition;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;
    private final ScaleProperty scale;

    TargetInfoSettings(final OverlayModule module) {
        this.enabled = new BooleanProperty("Enabled", true);
        this.followTarget = new BooleanProperty("Follow target", true);
        this.showHealthBar = new BooleanProperty("HealthBar", true);
        this.showTotems = new BooleanProperty("Totems", true);
        this.showDistance = new BooleanProperty("Distance", true);
        this.screenPosition = new ScreenPositionProperty("Screen Position", 0.43F, 0.65F);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        this.scale = ScaleProperty.newNVGElement();

        // When following the target, screen position is irrelevant (it will be anchored to the target's projected box).
        this.screenPosition.hideIf(this.followTarget::getValue);
        module.addProperties(new GroupProperty(
                "Target information",
                this.enabled,
                this.followTarget,
                this.showHealthBar,
                this.showTotems,
                this.showDistance,
                this.screenPosition,
                this.xOffset,
                this.yOffset,
                this.scale.get()
        ));
    }

    public boolean isEnabled() {
        return this.enabled.getValue();
    }

    public boolean isFollowTarget() {
        return this.followTarget.getValue();
    }

    public boolean isShowHealthBar() {
        return this.showHealthBar.getValue();
    }

    public boolean isShowTotems() {
        return this.showTotems.getValue();
    }

    public boolean isShowDistance() {
        return this.showDistance.getValue();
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
        return scale.getScale();
    }

}
