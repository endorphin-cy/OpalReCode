package wtf.opal.client.feature.module.impl.visual.overlay.impl.sessioninfo;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.event.EventDispatcher;
import wtf.opal.event.impl.game.packet.ReceivePacketEvent;
import wtf.opal.event.impl.game.player.PlayerCreateEvent;
import wtf.opal.event.impl.game.server.ServerConnectEvent;
import wtf.opal.event.impl.game.server.ServerDisconnectEvent;
import wtf.opal.event.subscriber.IEventSubscriber;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.misc.time.Stopwatch;
import wtf.opal.utility.render.ColorUtility;

import static org.lwjgl.nanovg.NanoVG.*;
import static org.lwjgl.nanovg.NanoVGGL3.NVG_IMAGE_NODELETE;
import static org.lwjgl.nanovg.NanoVGGL3.nvglCreateImageFromHandle;
import static wtf.opal.client.Constants.VG;
import static wtf.opal.client.Constants.mc;

public final class SessionInfoElement implements IOverlayElement, IEventSubscriber {

    private static final NVGTextRenderer BOLD = FontRepository.getFont("productsans-bold");
    private static final NVGTextRenderer MEDIUM = FontRepository.getFont("productsans-medium");

    // Vanilla uses this entity status for "use totem of undying" (byte 35) across modern versions.
    private static final int TOTEM_STATUS = 35;

    private final SessionInfoSettings settings;
    private final Stopwatch sessionStopwatch = new Stopwatch();
    private int localPops;

    private int cachedSkinGlId = -1;
    private int cachedSkinHandle = -1;

    public SessionInfoElement(final OverlayModule module) {
        this.settings = new SessionInfoSettings(module);
        EventDispatcher.subscribe(this);
    }

    @Subscribe
    public void onServerConnect(final ServerConnectEvent _event) {
        resetSession();
    }

    @Subscribe
    public void onServerDisconnect(final ServerDisconnectEvent _event) {
        resetSession();
    }

    @Subscribe
    public void onPlayerCreate(final PlayerCreateEvent _event) {
        resetSession();
    }

    @Subscribe
    public void onReceivePacket(final ReceivePacketEvent event) {
        if (!(event.getPacket() instanceof EntityStatusS2CPacket status)) {
            return;
        }

        if ((status.getStatus() & 0xFF) != TOTEM_STATUS) {
            return;
        }

        if (mc.world == null) {
            return;
        }

        final Entity e = status.getEntity(mc.world);
        if (!(e instanceof PlayerEntity player)) {
            return;
        }

        if (mc.player != null && player.getId() == mc.player.getId()) {
            localPops++;
        }
    }

    private void resetSession() {
        sessionStopwatch.reset();
        localPops = 0;
    }

    @Override
    public void render(final DrawContext context, final float delta, final boolean isBloom) {
        if (mc.player == null) {
            return;
        }

        final float scale = this.settings.getScale();
        final ScreenPositionProperty pos = this.settings.getScreenPosition();
        final float xOffset = this.settings.getXOffset();
        final float yOffset = this.settings.getYOffset();

        // Style: "Session Stats" header centered; left shows duration label + big timer; right shows avatar.
        final String header = "Session Stats";
        final String durationLabel = mc.getSession().getUsername();
        final String durationValue = formatPlayed(sessionStopwatch.getTime());

        final float headerSize = 11.5F;
        final float labelSize = 7.5F;
        final float valueSize = 12.0F;

        final float radius = 10F;
        final float padding = 7F;
        final float headerGap = 4F;
        final float dividerGap = 4F;

        final float avatarSize = 26F;
        final float avatarRadius = 6F;
        final float contentGap = 10F;

        final float headerH = BOLD.getStringHeight("A", headerSize);
        final float labelH = MEDIUM.getStringHeight("A", labelSize);
        final float valueH = BOLD.getStringHeight("A", valueSize);
        final float leftBlockH = labelH + 2F + valueH;
        final float contentH = Math.max(avatarSize, leftBlockH);

        final float leftBlockW = Math.max(
                MEDIUM.getStringWidth(durationLabel, labelSize),
                BOLD.getStringWidth(durationValue, valueSize)
        );

        final float minWidth = 170F;
        final float width = Math.max(
                minWidth,
                (padding * 2F) + leftBlockW + contentGap + avatarSize
        );

        final float height = (padding * 2F) + headerH + headerGap + dividerGap + contentH;

        final float x = pos.getScaledX() + xOffset;
        final float y = pos.getScaledY() + yOffset;

        pos.setWidth(width * scale);
        pos.setHeight(height * scale);

        NVGRenderer.scale(scale, x, y, 0, 0, () -> {
            // background
            NVGRenderer.roundedRect(x, y, width, height, radius, NVGRenderer.BLUR_PAINT);
            NVGRenderer.roundedRect(x, y, width, height, radius, 0x80090909);

            // glow pass: only shapes; text is blocked during bloom anyway.
            if (isBloom) {
                return;
            }

            // Header (centered)
            BOLD.drawString(
                    header,
                    x + width / 2F,
                    y + padding,
                    headerSize,
                    ColorUtility.getHudTextColor(1.0F),
                    false,
                    NVG_ALIGN_CENTER | NVG_ALIGN_TOP
            );

            // Divider
            final float dividerY = y + padding + headerH + (headerGap * 0.5F);
            NVGRenderer.rect(x + padding, dividerY, width - (padding * 2F), 1F, 0x55FFFFFF);

            // Content row
            final float contentTop = y + padding + headerH + headerGap + dividerGap;
            final float contentY = contentTop + Math.max(0.0F, (contentH - leftBlockH) * 0.5F);

            final float leftX = x + padding;
            final float rightX = x + width - padding - avatarSize;
            final float avatarY = contentTop + Math.max(0.0F, (contentH - avatarSize) * 0.5F);

            // Left block
            MEDIUM.drawString(durationLabel, leftX, contentY, labelSize, ColorUtility.getHudMutedTextColor(0.92F), false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
            BOLD.drawString(durationValue, leftX, contentY + labelH + 2F, valueSize, ColorUtility.getHudTextColor(1.0F), false, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);

            // Avatar (right)
            final int skinGlId = getLocalSkinGlId();
            if (skinGlId != -1) {
                final int handle = getOrCreateSkinHandle(skinGlId);
                if (handle != -1) {
                    nvgBeginPath(VG);

                    // Map the 8x8 face region (8..16, 8..16) onto the avatar quad.
                    final float faceScale = avatarSize / 8F;
                    nvgImagePattern(
                            VG,
                            rightX - (8F * faceScale),
                            avatarY - (8F * faceScale),
                            64F * faceScale,
                            64F * faceScale,
                            0,
                            handle,
                            1,
                            NVGRenderer.NVG_PAINT
                    );

                    nvgFillPaint(VG, NVGRenderer.NVG_PAINT);
                    nvgRoundedRect(VG, rightX, avatarY, avatarSize, avatarSize, avatarRadius);
                    nvgFill(VG);
                    nvgClosePath(VG);
                }
            }
        });
    }

    private int getLocalSkinGlId() {
        if (mc.player == null) {
            return -1;
        }
        final Identifier id = mc.player.getSkin().body().texturePath();
        return Integer.parseInt(mc.getTextureManager().getTexture(id).getGlTexture().getLabel());
    }

    private int getOrCreateSkinHandle(final int skinGlId) {
        if (skinGlId <= 0) {
            return -1;
        }

        if (cachedSkinHandle != -1 && cachedSkinGlId == skinGlId) {
            return cachedSkinHandle;
        }

        if (cachedSkinHandle != -1) {
            nvgDeleteImage(VG, cachedSkinHandle);
            cachedSkinHandle = -1;
        }

        cachedSkinGlId = skinGlId;
        cachedSkinHandle = nvglCreateImageFromHandle(VG, skinGlId, 64, 64, NVG_IMAGE_NODELETE);
        return cachedSkinHandle;
    }

    private String formatPlayed(final long ms) {
        final long totalSeconds = Math.max(0L, ms / 1000L);
        final long minutes = totalSeconds / 60L;
        final long seconds = totalSeconds % 60L;
        final long hours = minutes / 60L;
        final long remMinutes = minutes % 60L;

        if (hours > 0L) {
            return hours + "h " + remMinutes + "m";
        }
        return minutes + "m " + seconds + "s";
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
