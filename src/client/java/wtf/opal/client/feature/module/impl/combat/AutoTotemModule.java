package wtf.opal.client.feature.module.impl.combat;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.misc.time.Stopwatch;

import static wtf.opal.client.Constants.mc;

/**
 * AutoTotem (basic, buildable baseline).
 *
 * Keeps a Totem of Undying in the offhand when available.
 * This intentionally avoids complex damage simulation from the legacy /main reference.
 */
public final class AutoTotemModule extends Module {

    private final BooleanProperty onlyWhenSafeToSwap = new BooleanProperty("Only safe swap", true);
    private final BooleanProperty allowInContainers = new BooleanProperty("In containers", false);
    private final NumberProperty healthThreshold = new NumberProperty("Health", 0.0, 0.0, 36.0, 0.5);
    private final NumberProperty swapDelayMs = new NumberProperty("Swap delay", 75, 0, 500, 5);

    private final Stopwatch swapTimer = new Stopwatch();

    public AutoTotemModule() {
        super("AutoTotem", "Keeps a totem in your offhand automatically.", ModuleCategory.COMBAT);
        addProperties(onlyWhenSafeToSwap, allowInContainers, healthThreshold, swapDelayMs);
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null || mc.interactionManager == null) return;

        if (!swapTimer.hasTimeElapsed(swapDelayMs.getValue().longValue(), false)) {
            return;
        }

        // Optional health gate: when set > 0, only enforce totem below threshold.
        final double threshold = healthThreshold.getValue().doubleValue();
        if (threshold > 0.0) {
            final double hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
            if (hp > threshold) {
                return;
            }
        }

        if (mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
            return;
        }

        if (!allowInContainers.getValue()) {
            // Only operate when the player's own inventory handler is active; prevents swapping items out of chests.
            if (!(mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
                return;
            }
        }

        if (onlyWhenSafeToSwap.getValue()) {
            // Avoid swapping while using an item (shield, food, etc) to reduce desync and accidental cancels.
            if (mc.player.isUsingItem()) {
                return;
            }
        }

        final int totemSlotId = findInventorySlotId(Items.TOTEM_OF_UNDYING);
        if (totemSlotId == -1) {
            return;
        }

        // SlotActionType.SWAP with button=40 swaps with offhand.
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, totemSlotId, 40, SlotActionType.SWAP, mc.player);
        swapTimer.reset();
    }

    private int findInventorySlotId(final Item item) {
        if (mc.player == null) return -1;

        for (int slotId = 0; slotId < mc.player.currentScreenHandler.slots.size(); slotId++) {
            final Slot s = mc.player.currentScreenHandler.getSlot(slotId);
            if (s == null) continue;

            final ItemStack stack = s.getStack();
            if (stack == null || stack.isEmpty()) continue;

            // Only swap from the player's own inventory (prevents pulling from open containers when allowed).
            if (s.inventory != mc.player.getInventory()) continue;

            if (stack.getItem() == item) {
                return slotId;
            }
        }
        return -1;
    }
}

