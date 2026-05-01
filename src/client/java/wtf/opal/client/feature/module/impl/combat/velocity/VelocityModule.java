package wtf.opal.client.feature.module.impl.combat.velocity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.block.Blocks;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.BlockPos;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.mode.ModeProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.impl.game.packet.ReceivePacketEvent;
import wtf.opal.event.impl.game.player.movement.knockback.VelocityUpdateEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.misc.time.Stopwatch;
import wtf.opal.utility.player.PlayerUtility;

import static wtf.opal.client.Constants.mc;

/**
 * Re-coded Velocity based on /main "Velocity" module behavior.
 *
 * Notes:
 * - This module drives knockback reduction via VelocityUpdateEvent and some "lag back" helpers for Grim/Wall.
 * - It intentionally keeps the settings surface similar to the reference while staying stable in this codebase.
 */
public final class VelocityModule extends Module {

    public enum Mode {
        PLAIN("Plain"),
        GRIM("Grim"),
        WALL("Wall"),
        NONE("None");

        private final String name;

        Mode(final String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private final ModeProperty<Mode> mode = new ModeProperty<>("Mode", this, Mode.PLAIN);

    private final NumberProperty lagPause = new NumberProperty("LagPause", 50, 0, 500, 5);
    private final BooleanProperty ignorePearlLag = new BooleanProperty("IgnorePearlLag", true);
    private final NumberProperty phaseTime = new NumberProperty("PhaseTime", 250, 0, 1000, 10);

    private final BooleanProperty noRotation = new BooleanProperty("NoRotation", false);
    private final BooleanProperty cancelAll = new BooleanProperty("CancelAll", false);
    private final NumberProperty horizontal = new NumberProperty("Horizontal", 0.0, 0.0, 100.0, 1.0);
    private final NumberProperty vertical = new NumberProperty("Vertical", 0.0, 0.0, 100.0, 1.0);

    private final BooleanProperty whileLiquid = new BooleanProperty("WhileLiquid", false);
    private final BooleanProperty whileElytra = new BooleanProperty("FallFlying", false);
    private final BooleanProperty fishBob = new BooleanProperty("NoFishBob", true);

    private final Stopwatch lagBackTimer = new Stopwatch();
    private final Stopwatch pearlTimer = new Stopwatch();

    private boolean flag;

    public VelocityModule() {
        super("Velocity", "Reduces or nullifies your players velocity when being hit.", ModuleCategory.MOVEMENT);
        addProperties(
                mode,
                lagPause, ignorePearlLag, phaseTime,
                noRotation,
                cancelAll, horizontal, vertical,
                whileLiquid, whileElytra, fishBob
        );
    }

    @Override
    public String getSuffix() {
        if (mode.getValue() == Mode.NONE) return null;
        final String kb = cancelAll.getValue()
                ? "Cancel"
                : (horizontal.getValue().intValue() + "%, " + vertical.getValue().intValue() + "%");
        return mode.getValue() + ", " + kb;
    }

    @Subscribe
    public void onReceivePacket(final ReceivePacketEvent event) {
        if (mc.player == null || mc.world == null) return;

        if (event.getPacket() instanceof PlayerPositionLookS2CPacket) {
            // Server correction ("lag back") happened.
            if (!ignorePearlLag.getValue() || pearlTimer.hasTimeElapsed(phaseTime.getValue().longValue(), false)) {
                lagBackTimer.reset();
            }
            return;
        }

        if (fishBob.getValue() && event.getPacket() instanceof EntityStatusS2CPacket status && (status.getStatus() & 0xFF) == 31) {
            final Entity e = status.getEntity(mc.world);
            if (e instanceof FishingBobberEntity bobber && bobber.getHookedEntity() == mc.player) {
                event.setCancelled();
            }
        }
    }

    @Subscribe
    public void onVelocity(final VelocityUpdateEvent event) {
        if (mc.player == null) return;
        if (mode.getValue() == Mode.NONE) return;

        if (mc.player.isInFluid() && !whileLiquid.getValue()) return;
        // Avoid relying on isFallFlying() mappings differences; check gliding state instead.
        if (mc.player.isGliding() && !whileElytra.getValue()) return;

        if (mode.getValue() == Mode.GRIM || mode.getValue() == Mode.WALL) {
            if (!lagBackTimer.hasTimeElapsed(lagPause.getValue().longValue(), false)) {
                return;
            }
            // Only flag for a correction pulse when we're inside blocks; mirrors the reference behavior.
            if (PlayerUtility.isInsideBlock() && (event.getVelocityX() != 0.0 || event.getVelocityZ() != 0.0)) {
                flag = true;
            }
        }

        if (cancelAll.getValue()) {
            event.setCancelled();
            return;
        }

        final double h = horizontal.getValue().doubleValue() / 100.0;
        final double v = vertical.getValue().doubleValue() / 100.0;
        event.setVelocityX(event.getVelocityX() * h);
        event.setVelocityZ(event.getVelocityZ() * h);
        event.setVelocityY(event.getVelocityY() * v);
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        if (!flag) return;

        // Send a "keep position" pulse; some NCP-like checks will respond with a correction.
        if (lagBackTimer.hasTimeElapsed(lagPause.getValue().longValue(), false) && !PlayerUtility.isInsideBlock()) {
            flag = false;
            return;
        }

        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.Full(
                mc.player.getX(),
                mc.player.getY(),
                mc.player.getZ(),
                mc.player.getYaw(),
                mc.player.getPitch(),
                mc.player.isOnGround(),
                false
        ));

        // If standing on obsidian, poke STOP_DESTROY_BLOCK like the reference does (helps some grim/wall cases).
        final BlockPos down = mc.player.getBlockPos().down();
        if (mc.world != null && mc.world.getBlockState(down).getBlock() == Blocks.OBSIDIAN) {
            mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, down, mc.player.getHorizontalFacing().getOpposite()));
        }

        flag = false;
    }
}
