package wtf.opal.client.feature.module.impl.combat;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.hit.BlockHitResult;
import wtf.opal.client.feature.helper.impl.LocalDataWatch;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.mode.ModeProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.mixin.ClientPlayerInteractionManagerAccessor;
import wtf.opal.utility.player.InventoryUtility;

import java.util.Comparator;

import static wtf.opal.client.Constants.mc;

/**
 * A pragmatic AutoCrystal implementation.
 *
 * This is intentionally much simpler than "main/AutoCrystal" reference:
 * - Picks the nearest target player within range (ignoring friends).
 * - Breaks nearby crystals (closest to target).
 * - Places crystals on obsidian/bedrock around the target.
 *
 * It is meant to be stable and buildable in this codebase first; further features can be layered on.
 */
public final class AutoCrystalModule extends Module {

    public enum SwapMode {
        NONE,
        HOTBAR
    }

    private final BooleanProperty place = new BooleanProperty("Place", true);
    private final BooleanProperty breakCrystals = new BooleanProperty("Break", true);
    private final BooleanProperty preferOffhand = new BooleanProperty("Prefer offhand", true);

    private final NumberProperty targetRange = new NumberProperty("Target range", 10.0, 1.0, 20.0, 0.25);
    private final NumberProperty placeRange = new NumberProperty("Place range", 4.5, 1.0, 6.0, 0.1);
    private final NumberProperty breakRange = new NumberProperty("Break range", 4.5, 1.0, 6.0, 0.1);
    private final NumberProperty placeDelayMs = new NumberProperty("Place delay", 150, 0, 1000, 10);
    private final NumberProperty breakDelayMs = new NumberProperty("Break delay", 75, 0, 1000, 10);

    private final ModeProperty<SwapMode> swapMode = new ModeProperty<>("Swap", SwapMode.HOTBAR);

    private long lastPlaceMs;
    private long lastBreakMs;

    private int previousSlot = -1;

    public AutoCrystalModule() {
        super("AutoCrystal", "Automatically places/breaks crystals around targets.", ModuleCategory.COMBAT);
        addProperties(place, breakCrystals, preferOffhand, targetRange, placeRange, breakRange, placeDelayMs, breakDelayMs, swapMode);
    }

    @Override
    protected void onDisable() {
        // restore selected slot if we swapped
        if (previousSlot != -1 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
            syncSelectedSlot();
        }
        previousSlot = -1;
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }

        final PlayerEntity target = findTarget();
        if (target == null) {
            return;
        }

        final long now = System.currentTimeMillis();

        if (breakCrystals.getValue() && now - lastBreakMs >= breakDelayMs.getValue().longValue()) {
            if (tryBreakCrystal(target)) {
                lastBreakMs = now;
            }
        }

        if (place.getValue() && now - lastPlaceMs >= placeDelayMs.getValue().longValue()) {
            if (tryPlaceCrystal(target)) {
                lastPlaceMs = now;
            }
        }
    }

    private PlayerEntity findTarget() {
        final double range = targetRange.getValue().doubleValue();
        return mc.world.getPlayers()
                .stream()
                .filter(p -> p != null && p != mc.player && !p.isRemoved() && p.isAlive())
                .filter(p -> !LocalDataWatch.getFriendList().contains(p.getName().getString().toUpperCase()))
                .filter(p -> mc.player.squaredDistanceTo(p) <= range * range)
                .min(Comparator.comparingDouble(mc.player::squaredDistanceTo))
                .orElse(null);
    }

    private boolean tryBreakCrystal(final PlayerEntity target) {
        final double range = breakRange.getValue().doubleValue();
        final Box search = mc.player.getBoundingBox().expand(range);

        final EndCrystalEntity crystal = mc.world.getEntitiesByClass(EndCrystalEntity.class, search, e -> e != null && e.isAlive())
                .stream()
                .min(Comparator.comparingDouble(c -> c.squaredDistanceTo(target)))
                .orElse(null);

        if (crystal == null) {
            return false;
        }

        mc.interactionManager.attackEntity(mc.player, crystal);
        mc.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private boolean tryPlaceCrystal(final PlayerEntity target) {
        final Hand hand = ensureCrystalInHand();
        if (hand == null) {
            return false;
        }

        final double range = placeRange.getValue().doubleValue();
        final BlockPos base = findPlacePos(target.getBlockPos(), range);
        if (base == null) {
            return false;
        }

        final Vec3d hit = Vec3d.ofCenter(base).add(0.0, 0.5, 0.0);
        final BlockHitResult bhr = new BlockHitResult(hit, Direction.UP, base, false);

        mc.interactionManager.interactBlock(mc.player, hand, bhr);
        mc.player.swingHand(hand);
        return true;
    }

    private BlockPos findPlacePos(final BlockPos around, final double range) {
        // Scan a small cube around the target feet. Cheap and effective.
        final int r = (int) Math.ceil(range);
        BlockPos best = null;
        double bestScore = Double.POSITIVE_INFINITY;

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    final BlockPos base = around.add(dx, dy, dz);
                    if (!isValidCrystalBase(base)) continue;
                    if (!isCrystalSpaceClear(base)) continue;

                    final Vec3d placeCenter = Vec3d.ofCenter(base).add(0.0, 1.0, 0.0);
                    if (mc.player.squaredDistanceTo(placeCenter) > range * range) continue;

                    // Prefer positions close to the target horizontally.
                    final Vec3i d = base.subtract(around);
                    final double score = (d.getX() * d.getX()) + (d.getZ() * d.getZ()) + (Math.abs(d.getY()) * 0.35);

                    if (score < bestScore) {
                        bestScore = score;
                        best = base;
                    }
                }
            }
        }
        return best;
    }

    private static boolean isValidCrystalBase(final BlockPos base) {
        if (mc.world == null) return false;
        final Block b = mc.world.getBlockState(base).getBlock();
        return b == Blocks.OBSIDIAN || b == Blocks.BEDROCK;
    }

    private static boolean isCrystalSpaceClear(final BlockPos base) {
        if (mc.world == null) return false;

        final BlockPos up1 = base.up();
        final BlockPos up2 = base.up(2);

        if (!mc.world.getBlockState(up1).isAir()) return false;
        if (!mc.world.getBlockState(up2).isAir()) return false;

        // Ensure no entities occupy the crystal hitbox space.
        final Box box = new Box(up1.getX(), up1.getY(), up1.getZ(), up1.getX() + 1, up1.getY() + 2, up1.getZ() + 1);
        return mc.world.getOtherEntities(null, box, Entity::isAlive).isEmpty();
    }

    private Hand ensureCrystalInHand() {
        if (mc.player == null) return null;

        final boolean offhandHas = mc.player.getOffHandStack().getItem() == Items.END_CRYSTAL;
        final boolean mainHas = mc.player.getMainHandStack().getItem() == Items.END_CRYSTAL;

        if (preferOffhand.getValue() && offhandHas) return Hand.OFF_HAND;
        if (mainHas) return Hand.MAIN_HAND;
        if (offhandHas) return Hand.OFF_HAND;

        if (swapMode.getValue() == SwapMode.NONE) {
            return null;
        }

        final int slot = InventoryUtility.findItemInHotbar(Items.END_CRYSTAL);
        if (slot == -1) {
            return null;
        }

        if (previousSlot == -1) {
            previousSlot = mc.player.getInventory().getSelectedSlot();
        }

        mc.player.getInventory().setSelectedSlot(slot);
        syncSelectedSlot();
        return Hand.MAIN_HAND;
    }

    private void syncSelectedSlot() {
        if (mc.interactionManager == null) return;
        try {
            ((ClientPlayerInteractionManagerAccessor) mc.interactionManager).callSyncSelectedSlot();
        } catch (Throwable ignored) {
            // fallback: direct packet (some mappings/shims may differ)
            if (mc.getNetworkHandler() != null && mc.player != null) {
                mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(mc.player.getInventory().getSelectedSlot()));
            }
        }
    }
}

