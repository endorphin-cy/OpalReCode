package dev.aicoder.mod.modules.impl.movement;

import dev.aicoder.Endorphins;
import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.TravelEvent;
import dev.aicoder.api.events.impl.UpdateRotateEvent;
import dev.aicoder.api.utils.player.MovementUtil;
import dev.aicoder.api.events.impl.UpdateEvent;
import dev.aicoder.api.utils.math.Timer;
import dev.aicoder.api.utils.player.EntityUtil;
import dev.aicoder.api.utils.player.InventoryUtil;
import dev.aicoder.mod.modules.impl.client.AntiCheat;
import dev.aicoder.mod.modules.impl.movement.Sprint;
import dev.aicoder.asm.accessors.IFireworkRocketEntity;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ElytraItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

public class ArmorFly extends Module {
    public static ArmorFly INSTANCE;
    private final SliderSetting swapDelay = this.add(new SliderSetting("SwapDelay", 300.0, 0.0, 2000.0, 50.0).setSuffix("ms"));
    private final BooleanSetting noForceOnly = this.add(new BooleanSetting("NoForceOnly", true));
    private final SliderSetting forceSpeed = this.add(new SliderSetting("ForceSpeed", 0.25, 0.0, 2.0, 0.01, this.noForceOnly::getValue));
    private final BooleanSetting onlyAir = this.add(new BooleanSetting("OnlyAir", true));
    private final BooleanSetting autoStart = this.add(new BooleanSetting("AutoStart", true));
    private final BooleanSetting ghostHand = this.add(new BooleanSetting("GhostHand", true));
    private final BooleanSetting firework = this.add(new BooleanSetting("Firework", true).setParent());
    private final SliderSetting fireworkDelay = this.add(new SliderSetting("FireworkDelay", 1200.0, 0.0, 5000.0, 50.0, this.firework::isOpen).setSuffix("ms"));
    private final BooleanSetting packetInteract = this.add(new BooleanSetting("PacketInteract", true, this.firework::isOpen));
    private final BooleanSetting inventorySwap = this.add(new BooleanSetting("InventorySwap", true, this.firework::isOpen));
    private final BooleanSetting onlyOne = this.add(new BooleanSetting("OnlyOne", true, this.firework::isOpen));
    private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true, this.firework::isOpen));
    private final BooleanSetting motionStop = this.add(new BooleanSetting("MotionStop", false));
    private final Timer swapTimer = new Timer();
    private final Timer fireworkTimer = new Timer();
    private boolean prevPitch;
    private float prePitch;
    private float yaw;
    private float rotationPitch;

    public ArmorFly() {
        super("ArmorFly", Module.Category.Movement);
        this.setChinese("甲飞");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.swapTimer.reset();
        this.fireworkTimer.reset();
        if (!nullCheck()) {
            this.yaw = mc.player.getYaw();
            this.rotationPitch = mc.player.getPitch();
        }
        this.prevPitch = false;
    }

    @Override
    public void onDisable() {
        if (nullCheck()) {
            return;
        }
        if (this.prevPitch) {
            mc.player.setPitch(this.prePitch);
            this.prevPitch = false;
        }
        ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof ElytraItem) {
            int chestSlot = this.findChestplateSlot();
            if (chestSlot != -1) {
                this.swapArmor(chestSlot);
            }
        }
    }

    @EventListener
    public void onUpdate(UpdateEvent event) {
        if (nullCheck()) {
            return;
        }
        if (this.onlyAir.getValue() && mc.player.isOnGround()) {
            return;
        }
        if (this.noForceOnly.getValue()) {
            double speedSq = mc.player.getVelocity().lengthSquared();
            double minSpeed = this.forceSpeed.getValue();
            if (speedSq > minSpeed * minSpeed) {
                return;
            }
        }

        ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
        boolean wearingElytra = chest.getItem() instanceof ElytraItem;

        if (this.swapTimer.passedMs(this.swapDelay.getValue())) {
            boolean fallFlying = mc.player.isFallFlying();
            if (!wearingElytra && !fallFlying) {
                int elytraSlot = this.findUsableElytraSlot();
                if (elytraSlot != -1 && this.swapArmor(elytraSlot)) {
                    ItemStack swappedChest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
                    if (swappedChest.getItem() instanceof ElytraItem && ElytraItem.isUsable(swappedChest)) {
                        this.tryStartFallFlying();
                        this.swapArmor(elytraSlot);
                        EntityUtil.syncInventory();
                    }
                    this.swapTimer.reset();
                }
            } else if (wearingElytra && !fallFlying) {
                int chestSlot = this.findChestplateSlot();
                if (chestSlot != -1 && this.swapArmor(chestSlot)) {
                    EntityUtil.syncInventory();
                    this.swapTimer.reset();
                }
            }
        }

        if (this.firework.getValue() && mc.player.isFallFlying() && this.fireworkTimer.passedMs(this.fireworkDelay.getValue())) {
            if (this.useFirework()) {
                this.fireworkTimer.reset();
            }
        }
    }

    @EventListener(priority = -9999)
    public void onRotation(UpdateRotateEvent event) {
        if (nullCheck() || !mc.player.isFallFlying()) {
            return;
        }
        if (mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed() || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed()) {
            this.yaw = Sprint.getSprintYaw(mc.player.getYaw());
        } else if (this.motionStop.getValue()) {
            MovementUtil.setMotionX(0.0);
            MovementUtil.setMotionZ(0.0);
        }
        if (mc.options.jumpKey.isPressed()) {
            this.rotationPitch = -45.0f;
        } else if (mc.options.sneakKey.isPressed()) {
            this.rotationPitch = 45.0f;
        } else {
            this.rotationPitch = -1.9f;
        }
        event.setYaw(this.yaw);
        event.setPitch(this.rotationPitch);
    }

    @EventListener
    public void travel(TravelEvent event) {
        if (nullCheck() || !mc.player.isFallFlying() || AntiCheat.INSTANCE.movementSync()) {
            return;
        }
        if (event.isPre()) {
            this.prevPitch = true;
            this.prePitch = mc.player.getPitch();
            mc.player.setPitch(this.rotationPitch);
        } else if (this.prevPitch) {
            this.prevPitch = false;
            mc.player.setPitch(this.prePitch);
        }
    }

    private int findUsableElytraSlot() {
        for (int i = 0; i < 36; ++i) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.getItem() instanceof ElytraItem && ElytraItem.isUsable(stack)) {
                return i < 9 ? i + 36 : i;
            }
        }
        return -1;
    }

    private int findChestplateSlot() {
        for (int i = 0; i < 36; ++i) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.getItem() instanceof ArmorItem armor && armor.getSlotType() == EquipmentSlot.CHEST && !(stack.getItem() instanceof ElytraItem)) {
                return i < 9 ? i + 36 : i;
            }
        }
        return -1;
    }

    private boolean swapArmor(int slot) {
        if (slot < 0) {
            return false;
        }
        if (!this.ghostHand.getValue() && !EntityUtil.inInventory()) {
            return false;
        }
        if (slot >= 36) {
            int hotbar = slot - 36;
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, 6, hotbar, SlotActionType.SWAP, mc.player);
            return true;
        }
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, 6, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, 6, 0, SlotActionType.PICKUP, mc.player);
        return true;
    }

    private void tryStartFallFlying() {
        if (!this.autoStart.getValue()) {
            return;
        }
        if (mc.player.isFallFlying() || mc.player.isOnGround()) {
            return;
        }
        ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ElytraItem) || !ElytraItem.isUsable(chest)) {
            return;
        }
        mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
        mc.player.startFallFlying();
    }

    private boolean useFirework() {
        if (this.onlyOne.getValue()) {
            for (Entity entity : Endorphins.THREAD.getEntities()) {
                if (entity instanceof FireworkRocketEntity rocket &&
                        ((IFireworkRocketEntity)rocket).getShooter() == mc.player) {
                    return false;
                }
            }
        }
        if (this.usingPause.getValue() && mc.player.isUsingItem()) {
            return false;
        }

        if (mc.player.getMainHandStack().getItem() == Items.FIREWORK_ROCKET) {
            this.interactFirework();
            return true;
        }

        int hotbar = InventoryUtil.findItem(Items.FIREWORK_ROCKET);
        if (hotbar != -1) {
            int old = mc.player.getInventory().selectedSlot;
            InventoryUtil.switchToSlot(hotbar);
            this.interactFirework();
            InventoryUtil.switchToSlot(old);
            return true;
        }

        int invSlot = InventoryUtil.findItemInventorySlot(Items.FIREWORK_ROCKET);
        if (this.inventorySwap.getValue() && invSlot != -1) {
            if (!EntityUtil.inInventory() && !this.ghostHand.getValue()) {
                return false;
            }
            InventoryUtil.inventorySwap(invSlot, mc.player.getInventory().selectedSlot);
            this.interactFirework();
            InventoryUtil.inventorySwap(invSlot, mc.player.getInventory().selectedSlot);
            EntityUtil.syncInventory();
            return true;
        }
        return false;
    }

    private void interactFirework() {
        if (this.packetInteract.getValue()) {
            sendSequencedPacket(id -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, id, Endorphins.ROTATION.getLastYaw(), Endorphins.ROTATION.getLastPitch()));
        } else {
            mc.interactionManager.interactItem((PlayerEntity)mc.player, Hand.MAIN_HAND);
        }
    }
}
