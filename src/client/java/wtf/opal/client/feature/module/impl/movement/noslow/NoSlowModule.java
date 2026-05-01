package wtf.opal.client.feature.module.impl.movement.noslow;

import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import wtf.opal.client.feature.module.Module;
import wtf.opal.client.feature.module.ModuleCategory;
import wtf.opal.client.feature.module.property.impl.bool.BooleanProperty;
import wtf.opal.client.feature.module.property.impl.mode.ModeProperty;
import wtf.opal.event.impl.game.PreGameTickEvent;
import wtf.opal.event.impl.game.packet.SendPacketEvent;
import wtf.opal.event.subscriber.Subscribe;
import wtf.opal.utility.player.MoveUtility;

import static wtf.opal.client.Constants.mc;

/**
 * Re-coded NoSlow based on /main "NoSlow" behavior.
 *
 * Scope:
 * - Basic item-use noslow bypasses per mode.
 * - Optional GUI movement.
 */
public final class NoSlowModule extends Module {

    public enum Mode {
        VANILLA("Vanilla"),
        NCP("NCP"),
        GRIM("Grim"),
        GRIM_PACKET("GrimPacket"),
        DROP("Drop"),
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

    public enum Action {
        BLOCKABLE,
        USEABLE,
        BOW,
        NONE
    }

    private final ModeProperty<Mode> mode = new ModeProperty<>("Mode", this, Mode.VANILLA);

    private final BooleanProperty soulSand = new BooleanProperty("SoulSand", true);
    private final BooleanProperty sneak = new BooleanProperty("Sneak", false);
    private final BooleanProperty climb = new BooleanProperty("Climb", false);
    private final BooleanProperty guiMove = new BooleanProperty("Gui", true);
    private final BooleanProperty allowSneakInGui = new BooleanProperty("AllowSneak", false);
    private final BooleanProperty allowSprinting = new BooleanProperty("Allow sprinting", true);

    private boolean using;
    private int delayTicks;
    private Action action = Action.NONE;

    public NoSlowModule() {
        super("NoSlow", "Removes vanilla slowdowns such as item usage.", ModuleCategory.MOVEMENT);
        addProperties(mode, soulSand, sneak, climb, guiMove, allowSneakInGui, allowSprinting);
    }

    @Override
    public String getSuffix() {
        return mode.getValue().toString();
    }

    @Subscribe
    public void onPreTick(final PreGameTickEvent event) {
        if (mc.player == null) return;

        using = mc.player.isUsingItem();
        delayTicks = Math.max(0, delayTicks - 1);
        if (using) {
            delayTicks = 2;
        }

        // Determine action type (used by BlockUtility for blocking animations).
        if (mc.currentScreen == null && mc.getOverlay() == null) {
            switch (mc.player.getMainHandStack().getUseAction()) {
                case BLOCK, NONE -> action = Action.BLOCKABLE;
                case BOW -> action = Action.BOW;
                default -> action = Action.USEABLE;
            }
        } else {
            action = Action.NONE;
        }

        // GUI movement
        if (guiMove.getValue() && mc.currentScreen != null && !(mc.currentScreen instanceof ChatScreen)) {
            setKeyPressed(mc.options.forwardKey);
            setKeyPressed(mc.options.backKey);
            setKeyPressed(mc.options.leftKey);
            setKeyPressed(mc.options.rightKey);
            setKeyPressed(mc.options.jumpKey);
            setKeyPressed(mc.options.sprintKey);
            if (allowSneakInGui.getValue()) {
                setKeyPressed(mc.options.sneakKey);
            } else {
                mc.options.sneakKey.setPressed(false);
            }
        }

        // Item-use bypass packets (only when moving like the reference)
        if (using && !mc.player.hasVehicle() && !mc.player.isGliding()) {
            switch (mode.getValue()) {
                case NCP -> {
                    if (mc.getNetworkHandler() != null) {
                        mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(mc.player.getInventory().getSelectedSlot()));
                    }
                }
                case GRIM, GRIM_PACKET -> {
                    final Hand other = mc.player.getActiveHand() == Hand.OFF_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND;
                    // Use InteractionManager so sequence ids are correct.
                    mc.interactionManager.interactItem(mc.player, other);

                    if (mode.getValue() == Mode.GRIM_PACKET) {
                        // Mimic a quick pickup to disturb server-side item use, like the reference.
                        if (mc.player.currentScreenHandler != null) {
                            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, 1, 0, SlotActionType.PICKUP, mc.player);
                        }
                    }
                }
                default -> {
                }
            }
        }
    }

    @Subscribe
    public void onSendPacket(final SendPacketEvent event) {
        // Drop mode: when sending a use packet for food, send a DROP_ITEM action.
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        if (mode.getValue() != Mode.DROP) return;
        if (!MoveUtility.isMoving()) return;

        if (event.getPacket() instanceof net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket pkt
                && pkt.getHand() == Hand.MAIN_HAND
                && mc.player.getMainHandStack().getComponents().contains(DataComponentTypes.FOOD)) {
            mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.DROP_ITEM, BlockPos.ORIGIN, Direction.DOWN));
        }
    }

    private static void setKeyPressed(final KeyBinding key) {
        final int code = InputUtil.fromTranslationKey(key.getBoundKeyTranslationKey()).getCode();
        key.setPressed(InputUtil.isKeyPressed(mc.getWindow(), code));
    }

    public Action getAction() {
        return action;
    }

    public boolean noSlow() {
        return isEnabled() && mode.getValue() != Mode.NONE && ((mode.getValue() != Mode.DROP && mode.getValue() != Mode.GRIM_PACKET) || using);
    }

    public boolean soulSand() {
        return isEnabled() && soulSand.getValue();
    }

    public boolean climb() {
        return isEnabled() && climb.getValue();
    }

    public boolean isSneakCancelled() {
        return isEnabled() && sneak.getValue();
    }

    public boolean isSprintingAllowed() {
        return allowSprinting.getValue();
    }
}
