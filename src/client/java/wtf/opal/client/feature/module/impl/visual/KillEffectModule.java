package wtf.opal.client.feature.module.impl.visual;

import com.mojang.blaze3d.opengl.GlStateManager;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import wtf.opal.client.feature.helper.impl.LocalDataWatch;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.mode.ModeProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.impl.game.packet.ReceivePacketEvent;
import wtf.opal.event.impl.render.RenderWorldEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.misc.math.RandomUtility;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static wtf.opal.client.Constants.mc;

public final class KillEffectModule extends Module {

    private static final Identifier RING_TEXTURE = Identifier.of("opal", "textures/killeffect/yuanquan.png");
    private static final Identifier ARROW_TEXTURE = Identifier.of("opal", "textures/killeffect/jiantou.png");

    private final ModeProperty<KillEffectMode> mode = new ModeProperty<>("Mode", KillEffectMode.DEFAULT);

    // DEFAULT mode
    private final BooleanProperty lightning = new BooleanProperty("Lightning", true).hideIf(() -> !mode.is(KillEffectMode.DEFAULT));
    private final BooleanProperty levelUp = new BooleanProperty("LevelUp", true).hideIf(() -> !mode.is(KillEffectMode.DEFAULT));
    private final NumberProperty levelUpMaxPitch = new NumberProperty("LMaxPitch", 1.0, 0.0, 2.0, 0.1)
            .hideIf(() -> !mode.is(KillEffectMode.DEFAULT) || !levelUp.getValue());
    private final NumberProperty levelUpMinPitch = new NumberProperty("LMinPitch", 1.0, 0.0, 2.0, 0.1)
            .hideIf(() -> !mode.is(KillEffectMode.DEFAULT) || !levelUp.getValue());

    private final BooleanProperty trident = new BooleanProperty("Trident", false).hideIf(() -> !mode.is(KillEffectMode.DEFAULT));
    private final NumberProperty tridentMaxPitch = new NumberProperty("TMaxPitch", 1.0, 0.0, 2.0, 0.1)
            .hideIf(() -> !mode.is(KillEffectMode.DEFAULT) || !trident.getValue());
    private final NumberProperty tridentMinPitch = new NumberProperty("TMinPitch", 1.0, 0.0, 2.0, 0.1)
            .hideIf(() -> !mode.is(KillEffectMode.DEFAULT) || !trident.getValue());

    private final NumberProperty factor = new NumberProperty("Factor", 1, 1, 10, 1).hideIf(() -> !mode.is(KillEffectMode.DEFAULT));

    // HereHasALowiqDie mode
    private final NumberProperty durationSeconds = new NumberProperty("Duration", 3.0, 1.0, 10.0, 0.1).hideIf(() -> !mode.is(KillEffectMode.HereHasALowiqDie));
    private final NumberProperty scale = new NumberProperty("Scale", 1.0, 0.1, 3.0, 0.1).hideIf(() -> !mode.is(KillEffectMode.HereHasALowiqDie));
    private final BooleanProperty flash = new BooleanProperty("Flash", true).hideIf(() -> !mode.is(KillEffectMode.HereHasALowiqDie));

    private final List<DeathEffect> deathEffects = new ArrayList<>();
    private final Map<UUID, Float> lastHealth = new HashMap<>();

    public KillEffectModule() {
        super("KillEffect", "Kill effects (ported from /main).", ModuleCategory.VISUAL);
        addProperties(
                mode,
                lightning,
                levelUp,
                levelUpMaxPitch,
                levelUpMinPitch,
                trident,
                tridentMaxPitch,
                tridentMinPitch,
                factor,
                durationSeconds,
                scale,
                flash
        );
    }

    @Override
    public String getSuffix() {
        return mode.getValue().name();
    }

    @Override
    protected void onDisable() {
        deathEffects.clear();
        lastHealth.clear();
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.world == null || mc.player == null) {
            lastHealth.clear();
            return;
        }

        // Track deaths without relying on a specific entity-status id.
        for (final PlayerEntity p : mc.world.getPlayers()) {
            if (p == null || p == mc.player) continue;
            if (isFriendly(p)) continue;

            final float prev = lastHealth.getOrDefault(p.getUuid(), p.getHealth());
            final float now = p.getHealth();
            lastHealth.put(p.getUuid(), now);

            if (prev > 0.0f && (p.isDead() || now <= 0.0f)) {
                trigger(p);
            }
        }

        // Cleanup death decals
        if (mode.is(KillEffectMode.HereHasALowiqDie)) {
            final long now = System.currentTimeMillis();
            final long ttlMs = (long) (durationSeconds.getValue().doubleValue() * 1000.0);
            deathEffects.removeIf(e -> now - e.timestampMs > ttlMs);
        } else {
            deathEffects.clear();
        }
    }

    // Extra safety: if the server sends a status packet at death, trigger immediately when health is already <= 0.
    @Subscribe
    public void onReceivePacket(final ReceivePacketEvent event) {
        if (mc.world == null || mc.player == null) {
            return;
        }

        // Avoid hard-coding "death status" ids; just opportunistically trigger when a player is already dead.
        final Object pkt = event.getPacket();
        if (!(pkt instanceof net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket status)) {
            return;
        }

        final var entity = status.getEntity(mc.world);
        if (!(entity instanceof PlayerEntity p)) {
            return;
        }
        if (p == mc.player || isFriendly(p)) {
            return;
        }
        if (!(p.isDead() || p.getHealth() <= 0.0f)) {
            return;
        }

        final float prev = lastHealth.getOrDefault(p.getUuid(), 1.0f);
        lastHealth.put(p.getUuid(), 0.0f);
        if (prev > 0.0f) {
            trigger(p);
        }
    }

    @Subscribe
    public void onRenderWorld(final RenderWorldEvent event) {
        if (mc.world == null || !mode.is(KillEffectMode.HereHasALowiqDie)) {
            return;
        }

        final Iterator<DeathEffect> it = deathEffects.iterator();
        while (it.hasNext()) {
            final DeathEffect eff = it.next();
            if (!flash.getValue() || (System.currentTimeMillis() / 200L) % 2L == 0L) {
                drawEffect(event.matrixStack(), eff.x, eff.y, eff.z, 1.0f);
            }
        }
    }

    private void trigger(final PlayerEntity player) {
        if (player == null || mc.world == null) return;

        if (mode.is(KillEffectMode.DEFAULT)) {
            final int count = Math.max(1, factor.getValue().intValue());
            for (int i = 0; i < count; i++) {
                doEffect(player);
            }
            return;
        }

        // Avoid stacking duplicate decals in the same spot.
        for (final DeathEffect effect : deathEffects) {
            if (Math.abs(effect.x - player.getX()) < 0.5
                    && Math.abs(effect.y - (player.getY() + 1.0)) < 0.5
                    && Math.abs(effect.z - player.getZ()) < 0.5) {
                return;
            }
        }
        deathEffects.add(new DeathEffect(player.getX(), player.getY() + 1.0, player.getZ(), System.currentTimeMillis()));
    }

    private void doEffect(final PlayerEntity player) {
        final double x = player.getX();
        final double y = player.getY();
        final double z = player.getZ();

        if (lightning.getValue()) {
            final LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
            bolt.updatePosition(x, y, z);
            bolt.refreshPositionAfterTeleport(x, y, z);
            mc.world.addEntity(bolt);
        }

        if (levelUp.getValue()) {
            final float minPitch = (float) levelUpMinPitch.getValue().doubleValue();
            final float maxPitch = (float) levelUpMaxPitch.getValue().doubleValue();
            mc.world.playSound(
                    mc.player,
                    x,
                    y,
                    z,
                    SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS,
                    100.0f,
                    RandomUtility.getRandomFloat(minPitch, maxPitch)
            );
        }

        if (trident.getValue()) {
            final float minPitch = (float) tridentMinPitch.getValue().doubleValue();
            final float maxPitch = (float) tridentMaxPitch.getValue().doubleValue();
            mc.world.playSound(
                    mc.player,
                    x,
                    y,
                    z,
                    SoundEvents.ITEM_TRIDENT_THUNDER,
                    SoundCategory.MASTER,
                    999.0f,
                    RandomUtility.getRandomFloat(minPitch, maxPitch)
            );
        }
    }

    private void drawEffect(final MatrixStack matrices, final double x, final double y, final double z, final float alpha) {
        matrices.push();

        final double cameraX = mc.gameRenderer.getCamera().getPos().x;
        final double cameraY = mc.gameRenderer.getCamera().getPos().y;
        final double cameraZ = mc.gameRenderer.getCamera().getPos().z;
        matrices.translate(x - cameraX, y - cameraY, z - cameraZ);
        matrices.multiply(mc.gameRenderer.getCamera().getRotation());

        final float scaleValue = 0.0245f * (float) scale.getValue().doubleValue();
        matrices.scale(scaleValue, scaleValue, scaleValue);

        // Keep it simple + through-walls: use GL state toggles and vertex alpha.
        GlStateManager._enableBlend();
        GlStateManager._disableCull();
        GlStateManager._disableDepthTest();

        final VertexConsumerProvider.Immediate vcp = VertexConsumerProvider.immediate(new net.minecraft.client.util.BufferAllocator(256));
        drawTexture(vcp, RenderLayer.getEntityTranslucent(RING_TEXTURE), matrices, -32.0f, -32.0f, 64.0f, 64.0f, MathHelper.clamp(alpha, 0.0f, 1.0f));
        drawTexture(vcp, RenderLayer.getEntityTranslucent(ARROW_TEXTURE), matrices, -5.0f, -5.0f, 64.0f, 64.0f, MathHelper.clamp(alpha, 0.0f, 1.0f));
        vcp.draw();

        GlStateManager._enableCull();
        GlStateManager._enableDepthTest();
        GlStateManager._disableBlend();

        matrices.pop();
    }

    private static void drawTexture(final VertexConsumerProvider vcp,
                                    final RenderLayer layer,
                                    final MatrixStack matrices,
                                    final float x,
                                    final float y,
                                    final float width,
                                    final float height,
                                    final float alpha) {
        final VertexConsumer buffer = vcp.getBuffer(layer);
        final MatrixStack.Entry entry = matrices.peek();
        final int light = 0xF000F0; // fullbright

        buffer.vertex(entry, x, y + height, 0.0f)
                .color(1.0f, 1.0f, 1.0f, alpha)
                .texture(0.0f, 0.0f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, 0.0f, 0.0f, 1.0f);
        buffer.vertex(entry, x + width, y + height, 0.0f)
                .color(1.0f, 1.0f, 1.0f, alpha)
                .texture(1.0f, 0.0f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, 0.0f, 0.0f, 1.0f);
        buffer.vertex(entry, x + width, y, 0.0f)
                .color(1.0f, 1.0f, 1.0f, alpha)
                .texture(1.0f, 1.0f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, 0.0f, 0.0f, 1.0f);
        buffer.vertex(entry, x, y, 0.0f)
                .color(1.0f, 1.0f, 1.0f, alpha)
                .texture(0.0f, 1.0f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, 0.0f, 0.0f, 1.0f);
    }

    private static boolean isFriendly(final PlayerEntity player) {
        if (player == null) return true;
        return LocalDataWatch.getFriendList().contains(player.getName().getString().toUpperCase());
    }

    public enum KillEffectMode {
        DEFAULT,
        HereHasALowiqDie
    }

    private record DeathEffect(double x, double y, double z, long timestampMs) {
    }
}
