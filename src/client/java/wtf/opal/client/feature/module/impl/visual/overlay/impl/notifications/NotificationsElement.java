package wtf.opal.client.feature.module.impl.visual.overlay.impl.notifications;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import wtf.opal.client.OpalClient;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.notification.Notification;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.image.NVGImageRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.repository.ImageRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;
import wtf.opal.utility.render.animation.Animation;
import wtf.opal.utility.render.animation.Easing;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.nanovg.NanoVG.nvgShapeAntiAlias;
import static wtf.opal.client.Constants.VG;
import static wtf.opal.client.Constants.mc;

public final class NotificationsElement implements IOverlayElement {

    private static final NVGTextRenderer ICON_FONT = FontRepository.getFont("materialicons-regular");
    private static final NVGTextRenderer TITLE_FONT = FontRepository.getFont("productsans-bold");
    private static final NVGTextRenderer DESCRIPTION_FONT = FontRepository.getFont("productsans-medium");

    private final Map<Notification, Animation> animations = new HashMap<>();
    private final NotificationSettings settings;

    public NotificationsElement(final OverlayModule module) {
        this.settings = new NotificationSettings(module);
    }

    public NotificationSettings getSettings() {
        return this.settings;
    }

    @Override
    public void render(final DrawContext context, final float delta, boolean isBloom) {
        final List<Notification> notifications = OpalClient.getInstance().getNotificationManager().getNotifications();

        final float padding = 3;
        final float height = 21;
        final float iconSize = 14;
        final float xOffset = this.settings.getXOffset();
        final float yOffset = this.settings.getYOffset();
        final Window window = mc.getWindow();
        final float scaledWidth = window.getScaledWidth();
        final float scaledHeight = window.getScaledHeight();

        for (int i = 0; i < notifications.size(); i++) {
            final Notification notification = notifications.get(i);
            final Animation animation = animations.computeIfAbsent(notification, n -> new Animation(Easing.EASE_OUT_EXPO, 400));

            final String iconTexturePath = notification.getType().getIconTexturePath();
            final boolean usesToggleIcon = iconTexturePath != null;
            final float iconAreaW = usesToggleIcon ? 17.0F : (iconSize + padding);

            final float width = Math.max(
                    100,
                    iconAreaW + Math.max(
                            TITLE_FONT.getStringWidth(notification.getTitle(), 7) + (padding * 4),
                            DESCRIPTION_FONT.getStringWidth(notification.getDescription(), 7.5F)
                    )
            );

            final float endX = scaledWidth - width - padding + xOffset;

            if (!notification.hasExpired()) {
                animation.setStartValue(scaledWidth + xOffset);
            }
            animation.run(notification.hasExpired() ? scaledWidth + xOffset : endX);

            final float x = animation.getValue();
            final float y = scaledHeight - (padding * 2) - ((i + 1) * (height + padding)) + yOffset;

            final float progress = (float) notification.getTime() / notification.getDuration();
            final int iconColor = notification.getType().getIconColor();

            NVGRenderer.roundedRect(x, y, width, height, 4, NVGRenderer.BLUR_PAINT);
            NVGRenderer.roundedRect(x, y, width, height, 4, 0x80090909);

            nvgShapeAntiAlias(VG, false);
            NVGRenderer.roundedRectVaryingGradient(x + 0.5F, y + height - 4, (width - 0.5F) * progress, 4, 0, 0, progress > 0.95F ? 4 : 0, 4, Color.BITMASK, ColorUtility.applyOpacity(iconColor, 0.25F), 90);
            nvgShapeAntiAlias(VG, true);

            if (usesToggleIcon) {
                // The provided toggle assets are 48x48. Draw them square to avoid aspect distortion.
                final float iconBox = 14.0F;
                final float ix = x + padding + (iconAreaW - iconBox) * 0.5F;
                final float iy = y + (height - iconBox) * 0.5F;

                // Soft rounded backing behind the icon.
                NVGRenderer.roundedRect(ix - 1.0F, iy - 1.0F, iconBox + 2.0F, iconBox + 2.0F, 4.0F,
                        ColorUtility.applyOpacity(ColorUtility.darker(iconColor, 0.6F), 0.26F));

                final NVGImageRenderer img = ImageRepository.getImage(iconTexturePath, 0);
                if (img != null) {
                    img.drawImage(ix, iy, iconBox, iconBox);
                }
            } else {
                final float iconOffset = iconSize + padding;
                NVGRenderer.roundedRect(x + padding - 0.5F, y + padding / 2 + 0.5F, iconOffset, iconOffset, 2.75F, ColorUtility.applyOpacity(ColorUtility.darker(iconColor, 0.6F), 0.5F));
                ICON_FONT.drawString(notification.getType().getIcon(), x + padding + 1.25F, y + (padding * 3) + iconOffset / 2, iconSize, iconColor);
            }

            TITLE_FONT.drawString(notification.getTitle(), x + (padding * 2) + iconAreaW, y + (padding * 3), 7, ColorUtility.getHudTextColor(1.0F));
            DESCRIPTION_FONT.drawString(notification.getDescription(), x + (padding * 2) + iconAreaW, y + (padding * 3) + 7.5F, 6.5F, ColorUtility.getHudMutedTextColor(0.92F));

            if (notification.hasExpired() && animation.getValue() == scaledWidth + xOffset) {
                notifications.remove(notification);
                animations.remove(notification);
            }
        }
    }

    @Override
    public boolean isActive() {
        return !mc.getDebugHud().shouldShowDebugHud() && this.settings.isEnabled();
    }

    @Override
    public boolean isBloom() {
        return true;
    }
}
