package wtf.opal.client.feature.module.impl.visual.overlay.impl.notifications;

import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.GroupProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;

public final class NotificationSettings {

    private final BooleanProperty enabled;
    private final BooleanProperty moduleToggleNotifications;
    private final NumberProperty xOffset;
    private final NumberProperty yOffset;

    NotificationSettings(final OverlayModule module) {
        this.enabled = new BooleanProperty("Enabled", true);
        this.moduleToggleNotifications = new BooleanProperty("On module toggle", false);
        this.xOffset = new NumberProperty("X offset", 0, -500, 500, 1);
        this.yOffset = new NumberProperty("Y offset", 0, -500, 500, 1);
        module.addProperties(new GroupProperty("Notifications", moduleToggleNotifications, xOffset, yOffset));
    }

    public boolean isEnabled() {
        return enabled.getValue();
    }

    public boolean isModuleToggleNotifications() {
        return moduleToggleNotifications.getValue();
    }

    public float getXOffset() {
        return this.xOffset.getValue().floatValue();
    }

    public float getYOffset() {
        return this.yOffset.getValue().floatValue();
    }

}
