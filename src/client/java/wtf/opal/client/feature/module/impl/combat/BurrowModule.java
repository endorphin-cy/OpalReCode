package wtf.opal.client.feature.module.impl.combat;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.mode.ModeProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.mixin.ClientPlayerInteractionManagerAccessor;
import wtf.opal.utility.player.InventoryUtility;

import static wtf.opal.client.Constants.mc;

/**
 * Burrow (simplified port based on /main Burrow):
 * Places a block in your feet position by jumping and placing, then optionally sends a small "lag" move.
 */
public final class BurrowModule extends Module {

    public enum BlockMode {
        OBSIDIAN("Obsidian"),
        ENDER_CHEST("EnderChest");

        private final String name;

        BlockMode(final String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private final ModeProperty<BlockMode> blockMode = new ModeProperty<>("Block", this, BlockMode.OBSIDIAN);
    private final BooleanProperty packetPlace = new BooleanProperty("PacketPlace", true);
    private final BooleanProperty lag = new BooleanProperty("Lag", true);
    private final NumberProperty lagY = new NumberProperty("LagY", 2.0, 0.5, 6.0, 0.25);
    private final BooleanProperty autoDisable = new BooleanProperty("Disable", true);

    private int stage;
    private BlockPos targetPos;
    private int blockSlot = -1;

    public BurrowModule() {
        super("Burrow", "Places a block into your feet position.", ModuleCategory.COMBAT);
        addProperties(blockMode, packetPlace, lag, lagY, autoDisable);
    }

    @Override
    protected void onEnable() {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            setEnabled(false);
            return;
        }
        if (!mc.player.isOnGround()) {
            setEnabled(false);
            return;
        }

        targetPos = mc.player.getBlockPos();
        blockSlot = findBlockSlot();
        if (blockSlot == -1) {
            setEnabled(false);
            return;
        }

        stage = 0;
        mc.player.jump();
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (targetPos == null || blockSlot == -1) return;

        // wait until we are airborne a bit
        if (stage == 0) {
            if (mc.player.getY() > targetPos.getY() + 0.15) {
                stage = 1;
            }
            return;
        }

        if (stage == 1) {
            if (placeAt(targetPos, blockSlot)) {
                stage = 2;
            } else {
                stage = 3; // fail
            }
            return;
        }

        if (stage == 2) {
            if (lag.getValue() && mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                        mc.player.getX(),
                        mc.player.getY() + lagY.getValue().doubleValue(),
                        mc.player.getZ(),
                        false,
                        false
                ));
            }
            stage = 3;
        }

        if (stage == 3 && autoDisable.getValue()) {
            setEnabled(false);
        }
    }

    private int findBlockSlot() {
        return switch (blockMode.getValue()) {
            case OBSIDIAN -> InventoryUtility.findItemInHotbar(Items.OBSIDIAN);
            case ENDER_CHEST -> InventoryUtility.findItemInHotbar(Items.ENDER_CHEST);
        };
    }

    private boolean placeAt(final BlockPos pos, final int slot) {
        if (mc.player == null || mc.world == null) return false;

        if (!mc.world.getBlockState(pos).isReplaceable()) {
            return false;
        }

        // Find a neighbor we can click against
        for (final Direction dir : Direction.values()) {
            if (dir == Direction.UP) continue;
            final BlockPos neighbor = pos.offset(dir);
            if (mc.world.getBlockState(neighbor).isAir()) continue;

            final Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(dir.getVector()).multiply(0.5));
            final BlockHitResult bhr = new BlockHitResult(hit, dir.getOpposite(), neighbor, false);

            final int prev = mc.player.getInventory().getSelectedSlot();
            mc.player.getInventory().setSelectedSlot(slot);
            syncSelectedSlot();

            if (packetPlace.getValue()) {
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
            } else {
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
            }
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
