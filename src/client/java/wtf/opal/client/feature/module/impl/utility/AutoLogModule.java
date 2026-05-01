package wtf.opal.client.feature.module.impl.utility;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.entity.EquipmentSlot;
import wtf.opal.client.feature.helper.impl.player.TotemPopTracker;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.number.NumberProperty;
import wtf.opal.event.impl.game.PostGameTickEvent;
import wtf.opal.event.impl.game.server.ServerDisconnectEvent;
import wtf.opal.event.subscriber.Subscribe;

import static wtf.opal.client.Constants.mc;

/**
 * AutoLog (based on the /main reference):
 * - Disconnects when: totem pops, low armor durability, or too few totems.
 *
 * This is a client-side disconnect (no packet-kick trick) to avoid undefined behavior across servers.
 */
public final class AutoLogModule extends Module {

    private final BooleanProperty logOnEnable = new BooleanProperty("LogOnEnable", false);
    private final BooleanProperty onPop = new BooleanProperty("OnPop", true);
    private final BooleanProperty lowArmor = new BooleanProperty("LowArmor", true);
    private final BooleanProperty totemLess = new BooleanProperty("TotemLess", true);
    private final NumberProperty totems = new NumberProperty("Totems", 2, 0, 20, 1);
    private final BooleanProperty autoDisable = new BooleanProperty("AutoDisable", true);

    private int lastLocalPops;

    public AutoLogModule() {
        super("AutoLog", "Disconnects automatically to save your gear.", ModuleCategory.UTILITY);
        addProperties(logOnEnable, onPop, lowArmor, totemLess, totems, autoDisable);
    }

    @Override
    protected void onEnable() {
        lastLocalPops = getLocalPops();
        if (logOnEnable.getValue()) {
            disconnect("Enabled");
        }
    }

    @Subscribe
    public void onServerDisconnect(final ServerDisconnectEvent _event) {
        if (autoDisable.getValue()) {
            setEnabled(false);
        }
    }

    @Subscribe
    public void onPostTick(final PostGameTickEvent _event) {
        if (mc.player == null) return;

        if (totemLess.getValue()) {
            final int count = countTotems();
            if (count <= totems.getValue().intValue()) {
                disconnect("Too few totems (" + count + ")");
                return;
            }
        }

        if (lowArmor.getValue()) {
            for (final EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                final ItemStack armor = mc.player.getEquippedStack(slot);
                if (armor == null || armor.isEmpty() || !armor.isDamageable()) continue;
                final int max = armor.getMaxDamage();
                if (max <= 0) continue;
                final float durabilityLeft = 1.0F - (armor.getDamage() / (float) max);
                if (durabilityLeft <= 0.05F) {
                    disconnect("Armor durability under 5%");
                    return;
                }
            }
        }

        if (onPop.getValue()) {
            final int pops = getLocalPops();
            if (pops > lastLocalPops) {
                lastLocalPops = pops;
                disconnect("Totem popped");
            }
        }
    }

    private int getLocalPops() {
        if (mc.player == null) return 0;
        final TotemPopTracker t = TotemPopTracker.get();
        if (t == null) return 0;
        return t.getPops(mc.player);
    }

    private int countTotems() {
        if (mc.player == null) return 0;
        int count = 0;
        for (final ItemStack s : mc.player.getInventory().getMainStacks()) {
            if (s != null && !s.isEmpty() && s.getItem() == Items.TOTEM_OF_UNDYING) {
                count += s.getCount();
            }
        }
        final ItemStack off = mc.player.getOffHandStack();
        if (off != null && !off.isEmpty() && off.getItem() == Items.TOTEM_OF_UNDYING) {
            count += off.getCount();
        }
        return count;
    }

    private void disconnect(final String reason) {
        if (mc.getNetworkHandler() == null) {
            return;
        }
        if (mc.getNetworkHandler().getConnection() != null) {
            mc.getNetworkHandler().getConnection().disconnect(Text.literal("[AutoLog] " + reason));
        }
        if (autoDisable.getValue()) {
            setEnabled(false);
        }
    }
}
