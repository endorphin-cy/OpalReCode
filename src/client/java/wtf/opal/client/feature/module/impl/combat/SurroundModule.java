package wtf.opal.client.feature.module.impl.combat;

import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.mixin.ClientPlayerInteractionManagerAccessor;
import wtf.opal.utility.player.InventoryUtility;

import static wtf.opal.client.Constants.mc;

/**
 * Surround (simplified port based on /main Surround):
 * Places obsidian around the player.
 */
public final class SurroundModule extends Module {

    private final NumberProperty placeDelayMs = new NumberProperty("PlaceDelay", 50, 0, 500, 5);
    private final NumberProperty blocksPerTick = new NumberProperty("BlocksPer", 2, 1, 8, 1);
    private final BooleanProperty inAir = new BooleanProperty("InAir", true);
    private final BooleanProperty rotate = new BooleanProperty("Rotate", false);
    private final BooleanProperty autoDisable = new BooleanProperty("MoveDisable", false);

    private long lastPlaceMs;
    private BlockPos startPos;

    public SurroundModule() {
        super("Surround", "Surrounds you with obsidian.", ModuleCategory.COMBAT);
        addProperties(placeDelayMs, blocksPerTick, inAir, rotate, autoDisable);
    }

    @Override
    protected void onEnable() {
        if (mc.player == null || mc.world == null) {
            setEnabled(false);
            return;
        }
        startPos = mc.player.getBlockPos();
        lastPlaceMs = 0L;
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        if (!inAir.getValue() && !mc.player.isOnGround()) {
            return;
        }

        if (autoDisable.getValue() && startPos != null && !mc.player.getBlockPos().equals(startPos)) {
            setEnabled(false);
            return;
        }

        final long now = System.currentTimeMillis();
        if (now - lastPlaceMs < placeDelayMs.getValue().longValue()) {
            return;
        }

        final int obsSlot = InventoryUtility.findItemInHotbar(Items.OBSIDIAN);
        if (obsSlot == -1) {
            return;
        }

        int placed = 0;
        final BlockPos base = mc.player.getBlockPos();

        for (final Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            if (placed >= blocksPerTick.getValue().intValue()) break;
            final BlockPos pos = base.offset(dir);
            if (!mc.world.getBlockState(pos).isReplaceable()) continue;
            if (placeAt(pos, obsSlot)) {
                placed++;
            }
        }

        if (placed > 0) {
            lastPlaceMs = now;
        }
    }

    private boolean placeAt(final BlockPos pos, final int slot) {
        if (!mc.world.getBlockState(pos).isReplaceable()) return false;

        for (final Direction dir : Direction.values()) {
            if (dir == Direction.UP) continue;
            final BlockPos neighbor = pos.offset(dir);
            if (mc.world.getBlockState(neighbor).isAir()) continue;

            final Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(dir.getVector()).multiply(0.5));
            final BlockHitResult bhr = new BlockHitResult(hit, dir.getOpposite(), neighbor, false);

            final int prev = mc.player.getInventory().getSelectedSlot();
            mc.player.getInventory().setSelectedSlot(slot);
            syncSelectedSlot();

            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
            mc.player.swingHand(Hand.MAIN_HAND);

            mc.player.getInventory().setSelectedSlot(prev);
            syncSelectedSlot();
            return true;
        }
        return false;
    }

    private void syncSelectedSlot() {
        if (mc.interactionManager == null) return;
        try {
            ((ClientPlayerInteractionManagerAccessor) mc.interactionManager).callSyncSelectedSlot();
        } catch (Throwable ignored) {
        }
    }
}

