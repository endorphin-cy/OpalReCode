package wtf.opal.client.feature.module.impl.utility;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec2f;
import wtf.opal.client.feature.helper.impl.player.rotation.RotationHelper;
import wtf.opal.client.feature.helper.impl.player.rotation.model.impl.InstantRotationModel;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.mixin.ClientPlayerInteractionManagerAccessor;
import wtf.opal.utility.misc.time.Stopwatch;

import static wtf.opal.client.Constants.mc;

/**
 * AutoPot (based on /main AutoPot).
 *
 * Keeps selected splash potion effects active by automatically throwing splash potions.
 * This is a simplified port: it supports inventory swap from the player inventory, and hotbar switch.
 */
public final class AutoPotModule extends Module {

    private final NumberProperty delaySeconds = new NumberProperty("Delay", "s", 5.0, 0.0, 10.0, 0.1);
    private final BooleanProperty speed = new BooleanProperty("Speed", false);
    private final BooleanProperty resistance = new BooleanProperty("Resistance", false);
    private final BooleanProperty strength = new BooleanProperty("Strength", false);
    private final BooleanProperty slowFalling = new BooleanProperty("SlowFalling", false);

    private final BooleanProperty usingPause = new BooleanProperty("UsingPause", true);
    private final BooleanProperty onlyGround = new BooleanProperty("OnlyGround", false);
    private final BooleanProperty inventorySwap = new BooleanProperty("InventorySwap", true);

    private final Stopwatch timer = new Stopwatch();

    private int previousSlot = -1;

    public AutoPotModule() {
        super("AutoPot", "Automatically throws splash potions to keep effects active.", ModuleCategory.UTILITY);
        addProperties(delaySeconds, speed, resistance, strength, slowFalling, usingPause, onlyGround, inventorySwap);
    }

    @Override
    protected void onDisable() {
        if (previousSlot != -1 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
            syncSelectedSlot();
        }
        previousSlot = -1;
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        if (!timer.hasTimeElapsed((long) (delaySeconds.getValue().doubleValue() * 1000.0), false)) {
            return;
        }

        if (usingPause.getValue() && mc.player.isUsingItem()) {
            return;
        }

        if (onlyGround.getValue() && !mc.player.isOnGround()) {
            return;
        }

        // If inventorySwap is enabled, only do it while a handled screen is open (like the reference).
        if (inventorySwap.getValue() && !(mc.currentScreen instanceof HandledScreen<?>)) {
            return;
        }

        if (resistance.getValue() && (!mc.player.hasStatusEffect(StatusEffects.RESISTANCE) || getAmplifier(StatusEffects.RESISTANCE.value()) < 2)) {
            if (throwPotion(StatusEffects.RESISTANCE.value())) return;
        }
        if (speed.getValue() && !mc.player.hasStatusEffect(StatusEffects.SPEED)) {
            if (throwPotion(StatusEffects.SPEED.value())) return;
        }
        if (strength.getValue() && !mc.player.hasStatusEffect(StatusEffects.STRENGTH)) {
            if (throwPotion(StatusEffects.STRENGTH.value())) return;
        }
        if (slowFalling.getValue() && !mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)) {
            throwPotion(StatusEffects.SLOW_FALLING.value());
        }
    }

    private int getAmplifier(final StatusEffect effect) {
        for (final StatusEffectInstance inst : mc.player.getStatusEffects()) {
            if (inst.getEffectType().value() == effect) {
                return inst.getAmplifier();
            }
        }
        return -1;
    }

    private boolean throwPotion(final StatusEffect effect) {
        // Prefer inventory swap (search full inventory), else use hotbar.
        int hotbarSlot = findPotionHotbar(effect);
        int invSlotId = inventorySwap.getValue() ? findPotionInventorySlotId(effect) : -1;

        if (hotbarSlot == -1 && invSlotId == -1) {
            return false;
        }

        // Look straight down (server-side via rotation helper)
        RotationHelper.getHandler().rotate(new Vec2f(mc.player.getYaw(), 90.0F), InstantRotationModel.INSTANCE);

        if (invSlotId != -1) {
            // SWAP the potion stack into selected slot, use it, then swap back.
            final int selected = mc.player.getInventory().getSelectedSlot();
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, invSlotId, selected, net.minecraft.screen.slot.SlotActionType.SWAP, mc.player);
            mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, invSlotId, selected, net.minecraft.screen.slot.SlotActionType.SWAP, mc.player);
        } else {
            if (previousSlot == -1) {
                previousSlot = mc.player.getInventory().getSelectedSlot();
            }
            mc.player.getInventory().setSelectedSlot(hotbarSlot);
            syncSelectedSlot();
            mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            mc.player.getInventory().setSelectedSlot(previousSlot);
            syncSelectedSlot();
            previousSlot = -1;
        }

        timer.reset();
        return true;
    }

    private int findPotionHotbar(final StatusEffect effect) {
        for (int i = 0; i < 9; i++) {
            final ItemStack s = mc.player.getInventory().getStack(i);
            if (!isSplashPotion(s)) continue;
            if (hasEffect(s, effect)) return i;
        }
        return -1;
    }

    /**
     * Returns a ScreenHandler slot id suitable for clickSlot(), or -1.
     */
    private int findPotionInventorySlotId(final StatusEffect effect) {
        // ScreenHandler slots: 0..??, but we only want player's inventory.
        for (int slotId = 0; slotId < mc.player.currentScreenHandler.slots.size(); slotId++) {
            final var slot = mc.player.currentScreenHandler.getSlot(slotId);
            if (slot == null) continue;
            if (slot.inventory != mc.player.getInventory()) continue;

            final ItemStack s = slot.getStack();
            if (!isSplashPotion(s)) continue;
            if (hasEffect(s, effect)) return slotId;
        }
        return -1;
    }

    private static boolean isSplashPotion(final ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        final Item item = stack.getItem();
        return item == Items.SPLASH_POTION;
    }

    private static boolean hasEffect(final ItemStack stack, final StatusEffect effect) {
        final PotionContentsComponent pc = stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT);
        for (final StatusEffectInstance inst : pc.getEffects()) {
            if (inst.getEffectType().value() == effect) {
                return true;
            }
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
