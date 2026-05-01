package wtf.opal.client.notification;

public enum NotificationType {
    SUCCESS("\ue5ca", 0xFF2ECC71),
    ERROR("\ue5cd", 0xFFE74C3C),
    WARN("\ue002", 0xFFFDD235),
    INFO("\ue88f", 0xFF7097CF),

    // Module toggle tips (use texture icons, like Kappa)
    MODULE_ENABLED(null, 0xFFFFFFFF, "textures/icon/enabled.png"),
    MODULE_DISABLED(null, 0xFFFFFFFF, "textures/icon/disabled.png");

    private final String icon;
    private final int iconColor;
    private final String iconTexturePath;

    NotificationType(final String icon, final int iconColor) {
        this.icon = icon;
        this.iconColor = iconColor;
        this.iconTexturePath = null;
    }

    NotificationType(final String icon, final int iconColor, final String iconTexturePath) {
        this.icon = icon;
        this.iconColor = iconColor;
        this.iconTexturePath = iconTexturePath;
    }

    public String getIcon() {
        return icon;
    }

    public int getIconColor() {
        return iconColor;
    }

    public String getIconTexturePath() {
        return iconTexturePath;
    }
}
