package wtf.opal.client.feature.module.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.item.MaceItem;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Box;
import wtf.opal.client.OpalClient;
import wtf.opal.client.feature.helper.impl.LocalDataWatch;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.impl.combat.killaura.KillAuraModule;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.impl.game.player.interaction.AttackEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.mixin.ClientPlayerInteractionManagerAccessor;

import static wtf.opal.client.Constants.mc;

/**
 * NCP-oriented mace kill helper.
 *
 * Core idea (ported from "MaceKiller" reference):
 * - On attack while falling, spam a tiny Y-offset move packet to force/extend server fall state ("bounce").
 * - Optionally auto switch to mace.
 * - Optionally ensure KillAura is enabled while running.
 */
public final class NcpMaceKillModule extends Module {

    private final BooleanProperty autoSwitch = new BooleanProperty("Auto switch", true);
    private final BooleanProperty bounce = new BooleanProperty("Bounce", true);
    private final BooleanProperty autoKillAura = new BooleanProperty("Auto KillAura", true);

    private final NumberProperty minFallDistance = new NumberProperty("Min fall dist", 1.5, 0.5, 6.0, 0.1);
    private final NumberProperty bounceIntervalTicks = new NumberProperty("Bounce interval", 2, 1, 5, 1);
    private final NumberProperty timeoutTicks = new NumberProperty("Timeout", 200, 40, 400, 5);
    private final NumberProperty bounceCount = new NumberProperty("Bounce count", 6, 1, 20, 1);
    private final NumberProperty preLandOffset = new NumberProperty("Preland offset", 0.06, 0.0, 0.5, 0.01);

    private boolean killAuraWasEnabled;
    private int previousSlot = -1;

    private boolean shouldBounce;
    private double bounceStartY;
    private double preLandY;
    private int lastAttackTick;
    private int lastBounceTick;
    private int bouncesSent;

    public NcpMaceKillModule() {
        super("NcpMaceKill", "Helps landing mace hits by forcing fall state packets.", ModuleCategory.COMBAT);
        addProperties(autoSwitch, bounce, autoKillAura, minFallDistance, bounceIntervalTicks, bounceCount, preLandOffset, timeoutTicks);
    }

    @Override
    protected void onEnable() {
        if (mc.player == null) return;

        final KillAuraModule ka = OpalClient.getInstance().getModuleRepository().getModule(KillAuraModule.class);
        if (autoKillAura.getValue() && ka != null) {
            killAuraWasEnabled = ka.isEnabled();
            if (!killAuraWasEnabled) {
                ka.setEnabled(true);
            }
        } else {
            killAuraWasEnabled = false;
        }

        if (autoSwitch.getValue()) {
            switchToMace();
        }
    }

    @Override
    protected void onDisable() {
        final KillAuraModule ka = OpalClient.getInstance().getModuleRepository().getModule(KillAuraModule.class);
        if (autoKillAura.getValue() && ka != null && !killAuraWasEnabled) {
            ka.setEnabled(false);
        }

        if (previousSlot != -1 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
            syncSelectedSlot();
            previousSlot = -1;
        }

        resetState();
    }

    @Override
    public String getSuffix() {
        if (!bounce.getValue()) return null;
        if (shouldBounce) return "Back";
        return null;
    }

    @Subscribe
    public void onAttack(final AttackEvent event) {
        if (!bounce.getValue() || mc.player == null) return;

        final Entity target = event.getTarget();
        if (target == null || target == mc.player) return;

        // Friendly guard (keep behavior consistent with other combat features)
        if (LocalDataWatch.getFriendList().contains(target.getName().getString().toUpperCase())) {
            return;
        }

        // Only start bounce when attack is meaningful for mace damage
        if (!isValidAttackWindow()) {
            // Keep bounce active for chained hits: update start Y/timestamps.
            if (shouldBounce) {
                bounceStartY = mc.player.getY();
                lastAttackTick = mc.player.age;
            }
            return;
        }

        shouldBounce = true;
        bounceStartY = mc.player.getY();
        preLandY = estimatePreLandY();
        lastAttackTick = mc.player.age;
        lastBounceTick = 0;
        bouncesSent = 0;
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null) return;

        if (autoSwitch.getValue() && !isHoldingMace()) {
            switchToMace();
        }

        if (!bounce.getValue() || !shouldBounce) return;

        // Timeout: if we didn't attack again for a while, stop spamming packets.
        if (mc.player.age - lastAttackTick > timeoutTicks.getValue().intValue()) {
            resetState();
            return;
        }

        // Must be actually dropping (or already below the pre-land target).
        if (mc.player.getY() >= bounceStartY - 0.10 && mc.player.getY() > preLandY + 0.25) {
            resetState();
            return;
        }

        final int interval = bounceIntervalTicks.getValue().intValue();
        if (mc.player.age - lastBounceTick < interval) {
            return;
        }

        performBouncePacket(preLandY);
        lastBounceTick = mc.player.age;

        bouncesSent++;
        // Let users intentionally "lag back" by sending a short burst of packets post-hit.
        if (bouncesSent >= bounceCount.getValue().intValue()) {
            resetState();
        }
    }

    private boolean isValidAttackWindow() {
        if (mc.player == null) return false;

        final double min = minFallDistance.getValue().doubleValue();
        if (mc.player.fallDistance < (float) min) return false;

        if (mc.player.isTouchingWater() || mc.player.isInLava()) return false;
        if (mc.player.isClimbing()) return false;

        return true;
    }

    private void performBouncePacket(final double yTarget) {
        if (mc.player == null || mc.getNetworkHandler() == null) return;

        // Intentionally report a position slightly above the predicted landing height to encourage server correction
        // back to "pre-landing" elevation (useful for lag-mace combo behavior on NCP-like checks).
        final double bounceY = yTarget;

        final PlayerMoveC2SPacket.Full packet = new PlayerMoveC2SPacket.Full(
                mc.player.getX(),
                bounceY,
                mc.player.getZ(),
                mc.player.getYaw(),
                mc.player.getPitch(),
                false,
                false
        );

        mc.getNetworkHandler().sendPacket(packet);
    }

    private double estimatePreLandY() {
        if (mc.player == null || mc.world == null) {
            return mc.player != null ? mc.player.getY() : 0.0;
        }

        // Start from the current Y and scan down until collision would happen.
        // This is not perfect, but it gives a stable "just before landing" height.
        final Box base = mc.player.getBoundingBox();
        double y = mc.player.getY();
        final double maxScan = 6.0;
        final double step = 0.05;

        double scanned = 0.0;
        while (scanned < maxScan) {
            final double nextY = y - step;
            final Box next = base.offset(0.0, nextY - y, 0.0);
            final boolean collides = mc.world.getBlockCollisions(mc.player, next).iterator().hasNext();
            if (collides) {
                break;
            }
            y = nextY;
            scanned += step;
        }

        final double offset = preLandOffset.getValue().doubleValue();
        return y + Math.max(0.0, offset);
    }

    private void switchToMace() {
        if (mc.player == null) return;

        final int maceSlot = findMaceInHotbar();
        if (maceSlot < 0) return;

        if (previousSlot == -1) {
            previousSlot = mc.player.getInventory().getSelectedSlot();
        }

        mc.player.getInventory().setSelectedSlot(maceSlot);
        syncSelectedSlot();
    }

    private int findMaceInHotbar() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getMainStacks().get(i).getItem() instanceof MaceItem) {
                return i;
            }
        }
        return -1;
    }

    private boolean isHoldingMace() {
        return mc.player != null && mc.player.getMainHandStack().getItem() instanceof MaceItem;
    }

    private void syncSelectedSlot() {
        if (mc.interactionManager == null) return;
        try {
            ((ClientPlayerInteractionManagerAccessor) mc.interactionManager).callSyncSelectedSlot();
        } catch (Throwable ignored) {
        }
    }

    private void resetState() {
        shouldBounce = false;
        bounceStartY = 0.0;
        preLandY = 0.0;
        lastAttackTick = 0;
        lastBounceTick = 0;
        bouncesSent = 0;
    }
}
