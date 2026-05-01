package dev.aicoder.mod.modules.impl.misc;

import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.UpdateEvent;
import dev.aicoder.api.utils.math.Timer;
import dev.aicoder.api.utils.player.InventoryUtil;
import dev.aicoder.api.utils.player.RegearKitManager;
import dev.aicoder.api.utils.world.BlockUtil;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.impl.combat.AntiRegear;
import dev.aicoder.mod.modules.impl.player.PacketMine;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.EnumSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.PistonBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

public class ChestStealer extends Module {
    public static ChestStealer INSTANCE;
    public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
    public final Timer timeoutTimer = new Timer();
    private final int[] stealCountList = new int[15];
    private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true));
    private final SliderSetting disableTime = this.add(new SliderSetting("DisableTime", 500, 0, 1000));
    private final BooleanSetting place = this.add(new BooleanSetting("Place", true));
    private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
    private final BooleanSetting preferOpen = this.add(new BooleanSetting("PreferOpen", true));
    private final BooleanSetting open = this.add(new BooleanSetting("Open", true));
    private final SliderSetting range = this.add(new SliderSetting("MaxRange", 4.0, 0.0, 6.0, 0.1));
    private final SliderSetting minRange = this.add(new SliderSetting("MinRange", 1.0, 0.0, 3.0, 0.1));
    private final BooleanSetting mine = this.add(new BooleanSetting("Mine", true));
    private final EnumSetting<Mode> mode = this.add(new EnumSetting<Mode>("Mode", Mode.SMART));
    private final BooleanSetting take = this.add(new BooleanSetting("Take", true, () -> this.mode.is(Mode.SMART)));
    private final BooleanSetting smart = this.add(new BooleanSetting("Smart", true, () -> this.mode.is(Mode.SMART) && this.take.getValue()).setParent());
    private final BooleanSetting forceMove = this.add(new BooleanSetting("ForceQuickMove", true, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting crystal = this.add(new SliderSetting("Crystal", 256, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting exp = this.add(new SliderSetting("Exp", 256, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting totem = this.add(new SliderSetting("Totem", 6, 0, 36, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting gapple = this.add(new SliderSetting("Gapple", 128, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting obsidian = this.add(new SliderSetting("Obsidian", 64, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting web = this.add(new SliderSetting("Web", 64, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting glowstone = this.add(new SliderSetting("Glowstone", 128, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting anchor = this.add(new SliderSetting("Anchor", 128, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting pearl = this.add(new SliderSetting("Pearl", 16, 0, 64, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting piston = this.add(new SliderSetting("Piston", 64, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting redstone = this.add(new SliderSetting("RedStone", 64, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting bed = this.add(new SliderSetting("Bed", 256, 0, 512, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting speed = this.add(new SliderSetting("Speed", 1, 0, 8, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting resistance = this.add(new SliderSetting("Resistance", 1, 0, 8, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final SliderSetting strength = this.add(new SliderSetting("Strength", 1, 0, 8, () -> this.mode.is(Mode.SMART) && this.take.getValue() && this.smart.isOpen()));
    private final BooleanSetting closeAfterRegear = this.add(new BooleanSetting("CloseAfter", false, () -> this.mode.is(Mode.REGEAR)));
    private final SliderSetting regearSpeed = this.add(new SliderSetting("RegearSpeed", 1, 1, 1000, 1, () -> this.mode.is(Mode.REGEAR)).setSuffix("ms"));
    private final SliderSetting regearClicks = this.add(new SliderSetting("ClicksPerTick", 1, 1, 36, 1, () -> this.mode.is(Mode.REGEAR)));
    private final Timer timer = new Timer();
    private final Timer regearTimer = new Timer();
    private final List<BlockPos> openList = new ArrayList<BlockPos>();
    private final Map<Integer, String> regearExpectedInv = new HashMap<Integer, String>();
    public BlockPos placePos;
    private BlockPos openPos;
    private boolean opened = false;
    private boolean regearSetupDone = false;

    public ChestStealer() {
        super("ChestStealer", Module.Category.Misc);
        this.setChinese("\u81ea\u52a8\u8865\u7ed9");
        INSTANCE = this;
    }

    @Override
    public String getInfo() {
        return this.mode.getValue().toString();
    }

    public void setupRegear(String kitItems) {
        if (kitItems == null || kitItems.isEmpty()) {
            this.sendMessage("\u00a7cNo kit selected. Use .regear load <name>");
            this.regearExpectedInv.clear();
            return;
        }
        String[] items = kitItems.split(" ");
        if (items.length != 36) {
            this.sendMessage("\u00a7cInvalid kit data. Save the kit again.");
            this.regearExpectedInv.clear();
            return;
        }
        this.regearExpectedInv.clear();
        for (int i = 0; i < items.length; ++i) {
            if ("minecraft:air".equals(items[i])) continue;
            this.regearExpectedInv.put(i, items[i]);
        }
    }

    public void loadCurrentKit() {
        try {
            String currentKit = RegearKitManager.getCurrentKitName();
            String data = RegearKitManager.getCurrentKitData();
            if (data == null) {
                this.sendMessage("\u00a7cNo kit selected. Use .regear load <name>");
                return;
            }
            this.setupRegear(data);
            this.sendMessage(Formatting.GREEN + "Loaded kit: " + currentKit);
        }
        catch (Exception e) {
            this.sendMessage(Formatting.RED + "Error loading kit: " + e.getMessage());
        }
    }

    public int findShulker() {
        if (this.inventory.getValue()) {
            for (int i = 0; i < 36; ++i) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof ShulkerBoxBlock)) continue;
                return i < 9 ? i + 36 : i;
            }
            return -1;
        }
        return InventoryUtil.findClass(ShulkerBoxBlock.class);
    }

    @Override
    public void onEnable() {
        this.opened = false;
        this.openPos = null;
        this.timeoutTimer.reset();
        this.placePos = null;
        this.regearSetupDone = false;
        this.regearExpectedInv.clear();
        if (nullCheck() || !this.place.getValue()) {
            return;
        }
        this.doPlace();
    }

    @Override
    public void onDisable() {
        this.opened = false;
        this.regearSetupDone = false;
        this.regearExpectedInv.clear();
        if (this.mine.getValue() && this.placePos != null) {
            PacketMine.INSTANCE.mine(this.placePos);
        }
    }

    @EventListener
    public void onUpdate(UpdateEvent event) {
        if (this.mode.is(Mode.SMART) && this.smart.getValue()) {
            this.updateTargets();
        }
        this.openList.removeIf(pos -> !(mc.world.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock));
        if (!(mc.currentScreen instanceof ShulkerBoxScreen)) {
            this.handleWorldState();
            return;
        }
        this.opened = true;
        if (this.openPos != null) {
            this.openList.add(this.openPos);
        }
        if (!(mc.player.currentScreenHandler instanceof ShulkerBoxScreenHandler shulker)) {
            return;
        }
        if (this.mode.is(Mode.REGEAR)) {
            this.handleRegear(shulker);
        } else {
            this.handleSmartSteal(shulker);
        }
    }

    private void handleWorldState() {
        if (this.opened) {
            this.opened = false;
            if (this.autoDisable.getValue()) {
                this.timeoutToDisable();
            }
            if (this.mine.getValue() && this.openPos != null) {
                if (mc.world.getBlockState(this.openPos).getBlock() instanceof ShulkerBoxBlock) {
                    PacketMine.INSTANCE.mine(this.openPos);
                } else {
                    this.openPos = null;
                }
            }
            return;
        }
        if (!this.open.getValue()) {
            if (this.mode.is(Mode.SMART) && !this.take.getValue() && this.autoDisable.getValue()) {
                this.timeoutToDisable();
            }
            return;
        }
        if (this.placePos != null && MathHelper.sqrt((float)mc.player.squaredDistanceTo(this.placePos.toCenterPos())) <= this.range.getValue() && mc.world.isAir(this.placePos.up()) && (!this.timer.passed(500L) || mc.world.getBlockState(this.placePos).getBlock() instanceof ShulkerBoxBlock)) {
            if (mc.world.getBlockState(this.placePos).getBlock() instanceof ShulkerBoxBlock) {
                this.openPos = this.placePos;
                BlockUtil.clickBlock(this.placePos, BlockUtil.getClickSide(this.placePos), this.rotate.getValue());
            }
            return;
        }
        boolean found = false;
        for (BlockPos pos : BlockUtil.getSphere(this.range.getValueFloat())) {
            if (this.openList.contains(pos) || !((mc.world.isAir(pos.up()) || BlockUtil.canReplace(pos.up())) && mc.world.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock)) continue;
            this.openPos = pos;
            BlockUtil.clickBlock(pos, BlockUtil.getClickSide(pos), this.rotate.getValue());
            found = true;
            break;
        }
        if (!found && this.autoDisable.getValue()) {
            this.timeoutToDisable();
        }
    }

    private void handleSmartSteal(ShulkerBoxScreenHandler shulker) {
        if (!this.take.getValue()) {
            if (this.autoDisable.getValue()) {
                this.timeoutToDisable();
            }
            return;
        }
        boolean tookItem = false;
        block0: for (Slot slot : shulker.slots) {
            if (slot.id >= 27 || slot.getStack().isEmpty()) continue;
            Type type = this.needSteal(slot.getStack());
            if (!this.smart.getValue() || type == Type.QuickMove || type == Type.Stack && this.forceMove.getValue()) {
                mc.interactionManager.clickSlot(shulker.syncId, slot.id, 0, SlotActionType.QUICK_MOVE, mc.player);
                tookItem = true;
                continue;
            }
            if (type != Type.Stack) continue;
            for (int slotIndex = 0; slotIndex < 36; ++slotIndex) {
                ItemStack stack = mc.player.getInventory().getStack(slotIndex);
                if (stack.isEmpty() || !stack.isStackable() || stack.getItem() != slot.getStack().getItem() || stack.getCount() >= stack.getMaxCount()) continue;
                int target = (slotIndex < 9 ? slotIndex + 36 : slotIndex) + 18;
                mc.interactionManager.clickSlot(shulker.syncId, slot.id, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(shulker.syncId, target, 0, SlotActionType.PICKUP, mc.player);
                mc.interactionManager.clickSlot(shulker.syncId, slot.id, 0, SlotActionType.PICKUP, mc.player);
                tookItem = true;
                continue block0;
            }
        }
        if (this.autoDisable.getValue() && !tookItem) {
            this.timeoutToDisable();
        }
    }

    private void handleRegear(ShulkerBoxScreenHandler shulker) {
        if (!this.regearSetupDone) {
            this.loadCurrentKit();
            this.regearSetupDone = true;
        }
        if (this.regearExpectedInv.isEmpty()) {
            return;
        }
        this.doRegear(shulker);
        if (this.autoDisable.getValue() && this.closeAfterRegear.getValue()) {
            this.timeoutToDisable();
        }
    }

    private void doPlace() {
        int oldSlot = mc.player.getInventory().selectedSlot;
        double bestDistance = Double.MAX_VALUE;
        BlockPos bestPos = null;
        for (BlockPos pos : BlockUtil.getSphere(this.range.getValueFloat())) {
            if (!mc.world.isAir(pos.up())) continue;
            if (this.preferOpen.getValue() && mc.world.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock) {
                return;
            }
            double distance = MathHelper.sqrt((float)mc.player.squaredDistanceTo(pos.toCenterPos()));
            if (distance < this.minRange.getValue() || !BlockUtil.clientCanPlace(pos, false) || !BlockUtil.isStrictDirection(pos.offset(Direction.DOWN), Direction.UP) || !BlockUtil.canClick(pos.offset(Direction.DOWN)) || bestPos != null && !(distance < bestDistance)) continue;
            bestDistance = distance;
            bestPos = pos;
        }
        if (bestPos == null) {
            this.sendMessage("\u00a74No place position found.");
            return;
        }
        int shulkerSlot = this.findShulker();
        if (shulkerSlot == -1) {
            this.sendMessage("\u00a74No shulker box found.");
            return;
        }
        if (this.inventory.getValue()) {
            InventoryUtil.inventorySwap(shulkerSlot, oldSlot);
            this.placeBlock(bestPos);
            this.placePos = bestPos;
            InventoryUtil.inventorySwap(shulkerSlot, oldSlot);
        } else {
            InventoryUtil.switchToSlot(shulkerSlot);
            this.placeBlock(bestPos);
            this.placePos = bestPos;
            InventoryUtil.switchToSlot(oldSlot);
        }
        this.timer.reset();
    }

    private void placeBlock(BlockPos pos) {
        AntiRegear.INSTANCE.safe.add(pos);
        BlockUtil.clickBlock(pos.offset(Direction.DOWN), Direction.UP, this.rotate.getValue());
    }

    private void updateTargets() {
        this.stealCountList[0] = (int)(this.crystal.getValue() - InventoryUtil.getItemCount(Items.END_CRYSTAL));
        this.stealCountList[1] = (int)(this.exp.getValue() - InventoryUtil.getItemCount(Items.EXPERIENCE_BOTTLE));
        this.stealCountList[2] = (int)(this.totem.getValue() - InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING));
        this.stealCountList[3] = (int)(this.gapple.getValue() - InventoryUtil.getItemCount(Items.ENCHANTED_GOLDEN_APPLE));
        this.stealCountList[4] = (int)(this.obsidian.getValue() - InventoryUtil.getItemCount(Blocks.OBSIDIAN.asItem()));
        this.stealCountList[5] = (int)(this.web.getValue() - InventoryUtil.getItemCount(Blocks.COBWEB.asItem()));
        this.stealCountList[6] = (int)(this.glowstone.getValue() - InventoryUtil.getItemCount(Blocks.GLOWSTONE.asItem()));
        this.stealCountList[7] = (int)(this.anchor.getValue() - InventoryUtil.getItemCount(Blocks.RESPAWN_ANCHOR.asItem()));
        this.stealCountList[8] = (int)(this.pearl.getValue() - InventoryUtil.getItemCount(Items.ENDER_PEARL));
        this.stealCountList[9] = (int)(this.piston.getValue() - InventoryUtil.getItemCount(Blocks.PISTON.asItem()) - InventoryUtil.getItemCount(Blocks.STICKY_PISTON.asItem()));
        this.stealCountList[10] = (int)(this.redstone.getValue() - InventoryUtil.getItemCount(Blocks.REDSTONE_BLOCK.asItem()));
        this.stealCountList[11] = (int)(this.bed.getValue() - InventoryUtil.getItemCount(BedBlock.class));
        this.stealCountList[12] = (int)(this.speed.getValue() - InventoryUtil.getPotionCount((StatusEffect)StatusEffects.SPEED.value()));
        this.stealCountList[13] = (int)(this.resistance.getValue() - InventoryUtil.getPotionCount((StatusEffect)StatusEffects.RESISTANCE.value()));
        this.stealCountList[14] = (int)(this.strength.getValue() - InventoryUtil.getPotionCount((StatusEffect)StatusEffects.STRENGTH.value()));
    }

    private Type needSteal(ItemStack stack) {
        if (stack.getItem().equals(Items.END_CRYSTAL) && this.stealCountList[0] > 0) {
            this.stealCountList[0] -= stack.getCount();
            return this.stealCountList[0] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Items.EXPERIENCE_BOTTLE) && this.stealCountList[1] > 0) {
            this.stealCountList[1] -= stack.getCount();
            return this.stealCountList[1] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Items.TOTEM_OF_UNDYING) && this.stealCountList[2] > 0) {
            this.stealCountList[2] -= stack.getCount();
            return this.stealCountList[2] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Items.ENCHANTED_GOLDEN_APPLE) && this.stealCountList[3] > 0) {
            this.stealCountList[3] -= stack.getCount();
            return this.stealCountList[3] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Blocks.OBSIDIAN.asItem()) && this.stealCountList[4] > 0) {
            this.stealCountList[4] -= stack.getCount();
            return this.stealCountList[4] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Blocks.COBWEB.asItem()) && this.stealCountList[5] > 0) {
            this.stealCountList[5] -= stack.getCount();
            return this.stealCountList[5] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Blocks.GLOWSTONE.asItem()) && this.stealCountList[6] > 0) {
            this.stealCountList[6] -= stack.getCount();
            return this.stealCountList[6] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Blocks.RESPAWN_ANCHOR.asItem()) && this.stealCountList[7] > 0) {
            this.stealCountList[7] -= stack.getCount();
            return this.stealCountList[7] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Items.ENDER_PEARL) && this.stealCountList[8] > 0) {
            this.stealCountList[8] -= stack.getCount();
            return this.stealCountList[8] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof PistonBlock && this.stealCountList[9] > 0) {
            this.stealCountList[9] -= stack.getCount();
            return this.stealCountList[9] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem().equals(Blocks.REDSTONE_BLOCK.asItem()) && this.stealCountList[10] > 0) {
            this.stealCountList[10] -= stack.getCount();
            return this.stealCountList[10] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof BedBlock && this.stealCountList[11] > 0) {
            this.stealCountList[11] -= stack.getCount();
            return this.stealCountList[11] < 0 ? Type.Stack : Type.QuickMove;
        }
        if (Item.getRawId(stack.getItem()) == Item.getRawId(Items.SPLASH_POTION)) {
            PotionContentsComponent potionContentsComponent = stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT);
            for (StatusEffectInstance effect : potionContentsComponent.getEffects()) {
                if (effect.getEffectType().value() == StatusEffects.SPEED.value() && this.stealCountList[12] > 0) {
                    this.stealCountList[12] -= stack.getCount();
                    return this.stealCountList[12] < 0 ? Type.Stack : Type.QuickMove;
                }
                if (effect.getEffectType().value() == StatusEffects.RESISTANCE.value() && this.stealCountList[13] > 0) {
                    this.stealCountList[13] -= stack.getCount();
                    return this.stealCountList[13] < 0 ? Type.Stack : Type.QuickMove;
                }
                if (effect.getEffectType().value() != StatusEffects.STRENGTH.value() || this.stealCountList[14] <= 0) continue;
                this.stealCountList[14] -= stack.getCount();
                return this.stealCountList[14] < 0 ? Type.Stack : Type.QuickMove;
            }
        }
        return Type.None;
    }

    private void timeoutToDisable() {
        if (this.timeoutTimer.passed(this.disableTime.getValueInt())) {
            this.disable();
        }
    }

    private boolean isSlotCorrect(String expectedItemKey, ItemStack currentStack) {
        if (currentStack.isEmpty()) {
            return "minecraft:air".equals(expectedItemKey);
        }
        if (currentStack.getItem() instanceof PotionItem && expectedItemKey.contains("potion")) {
            boolean isSplashPotion = currentStack.getItem() instanceof SplashPotionItem;
            boolean expectedSplash = expectedItemKey.contains("splash");
            return isSplashPotion == expectedSplash;
        }
        return currentStack.getItem().getTranslationKey().equals(expectedItemKey);
    }

    private boolean needsItem(ItemStack currentStack, String expectedItem) {
        if (currentStack.isEmpty()) {
            return true;
        }
        return !this.isSlotCorrect(expectedItem, currentStack);
    }

    private int getContainerSlot(int playerSlot, ShulkerBoxScreenHandler handler) {
        boolean singleChestSize = handler.slots.size() == 63;
        return playerSlot < 9 ? playerSlot + (singleChestSize ? 54 : 81) : playerSlot + (singleChestSize ? 18 : 45);
    }

    private int findItemInShulker(String expectedItem, ShulkerBoxScreenHandler handler, int excludeSlot) {
        int maxSearch = handler.slots.size() == 63 ? 27 : 54;
        int bestSlot = -1;
        int bestCount = 0;
        for (int i = 0; i < maxSearch; ++i) {
            if (i == excludeSlot) continue;
            ItemStack stack = handler.slots.get(i).getStack();
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof PotionItem && expectedItem.contains("potion")) {
                boolean isSplashPotion = stack.getItem() instanceof SplashPotionItem;
                boolean expectedSplash = expectedItem.contains("splash");
                if (isSplashPotion != expectedSplash || stack.getCount() <= bestCount) continue;
                bestCount = stack.getCount();
                bestSlot = i;
                continue;
            }
            if (!stack.getItem().getTranslationKey().equals(expectedItem) || stack.getCount() <= bestCount) continue;
            bestCount = stack.getCount();
            bestSlot = i;
            if (bestCount >= 64) {
                break;
            }
        }
        return bestSlot;
    }

    private int findEmptySlotInShulker(ShulkerBoxScreenHandler handler) {
        int maxSearch = handler.slots.size() == 63 ? 27 : 54;
        for (int i = 0; i < maxSearch; ++i) {
            if (!handler.slots.get(i).getStack().isEmpty()) continue;
            return i;
        }
        return -1;
    }

    private int findMergeableStack(ShulkerBoxScreenHandler handler, int targetSlot) {
        int maxSearch = handler.slots.size() == 63 ? 27 : 54;
        ItemStack targetStack = handler.slots.get(targetSlot).getStack();
        if (targetStack.isEmpty() || targetStack.getCount() >= targetStack.getMaxCount()) {
            return -1;
        }
        for (int i = 0; i < maxSearch; ++i) {
            if (i == targetSlot) continue;
            ItemStack stack = handler.slots.get(i).getStack();
            if (stack.isEmpty() || stack.getItem() != targetStack.getItem()) continue;
            if (stack.getItem() instanceof PotionItem) {
                boolean stackSplash = stack.getItem() instanceof SplashPotionItem;
                boolean targetSplash = targetStack.getItem() instanceof SplashPotionItem;
                if (stackSplash == targetSplash) {
                    return i;
                }
                continue;
            }
            if (!stack.getItem().getTranslationKey().equals(targetStack.getItem().getTranslationKey())) continue;
            return i;
        }
        return -1;
    }

    private void performPickupAction(ShulkerBoxScreenHandler handler, int sourceSlot, int targetSlot) {
        mc.interactionManager.clickSlot(handler.syncId, sourceSlot, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(handler.syncId, targetSlot, 0, SlotActionType.PICKUP, mc.player);
        if (!handler.getCursorStack().isEmpty()) {
            mc.interactionManager.clickSlot(handler.syncId, sourceSlot, 0, SlotActionType.PICKUP, mc.player);
        }
    }

    private void performMergeAction(ShulkerBoxScreenHandler handler, int sourceSlot, int targetSlot) {
        ItemStack sourceStack = handler.slots.get(sourceSlot).getStack();
        ItemStack targetStack = handler.slots.get(targetSlot).getStack();
        if (sourceStack.isEmpty() || targetStack.isEmpty()) {
            return;
        }
        int spaceLeft = targetStack.getMaxCount() - targetStack.getCount();
        int movable = Math.min(spaceLeft, sourceStack.getCount());
        if (movable <= 0) {
            return;
        }
        if (sourceStack.getCount() == movable) {
            mc.interactionManager.clickSlot(handler.syncId, sourceSlot, 0, SlotActionType.QUICK_MOVE, mc.player);
            return;
        }
        mc.interactionManager.clickSlot(handler.syncId, sourceSlot, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(handler.syncId, targetSlot, 0, SlotActionType.PICKUP, mc.player);
        if (!handler.getCursorStack().isEmpty()) {
            mc.interactionManager.clickSlot(handler.syncId, sourceSlot, 0, SlotActionType.PICKUP, mc.player);
        }
    }

    private boolean checkAllItemsCorrect(ShulkerBoxScreenHandler handler) {
        for (Map.Entry<Integer, String> entry : this.regearExpectedInv.entrySet()) {
            int targetSlot = this.getContainerSlot(entry.getKey(), handler);
            if (targetSlot < 0 || targetSlot >= handler.slots.size()) continue;
            if (this.isSlotCorrect(entry.getValue(), handler.slots.get(targetSlot).getStack())) continue;
            return false;
        }
        return true;
    }

    private void doRegear(ShulkerBoxScreenHandler handler) {
        if (!this.regearTimer.passed((long)this.regearSpeed.getValueInt())) {
            return;
        }
        int actions = 0;
        for (Map.Entry<Integer, String> entry : this.regearExpectedInv.entrySet()) {
            if (actions >= this.regearClicks.getValueInt()) {
                break;
            }
            int targetSlot = this.getContainerSlot(entry.getKey(), handler);
            if (targetSlot < 0 || targetSlot >= handler.slots.size()) {
                continue;
            }
            String expectedItem = entry.getValue();
            ItemStack targetStack = handler.slots.get(targetSlot).getStack();
            if (expectedItem.contains("shulker_box")) {
                if (!targetStack.isEmpty()) {
                    int emptySlot = this.findEmptySlotInShulker(handler);
                    if (emptySlot != -1) {
                        this.performPickupAction(handler, targetSlot, emptySlot);
                        ++actions;
                    }
                }
                continue;
            }
            if (this.needsItem(targetStack, expectedItem)) {
                int sourceSlot = this.findItemInShulker(expectedItem, handler, targetSlot);
                if (sourceSlot != -1) {
                    this.performPickupAction(handler, sourceSlot, targetSlot);
                    ++actions;
                    continue;
                }
                if (!targetStack.isEmpty() && !this.isSlotCorrect(expectedItem, targetStack)) {
                    int emptySlot = this.findEmptySlotInShulker(handler);
                    if (emptySlot != -1) {
                        this.performPickupAction(handler, targetSlot, emptySlot);
                        ++actions;
                    }
                }
                continue;
            }
            if (targetStack.getCount() >= targetStack.getMaxCount()) continue;
            int mergeSlot = this.findMergeableStack(handler, targetSlot);
            if (mergeSlot == -1) continue;
            this.performMergeAction(handler, mergeSlot, targetSlot);
            ++actions;
        }
        this.regearTimer.reset();
        if (this.checkAllItemsCorrect(handler) && this.closeAfterRegear.getValue()) {
            mc.currentScreen.close();
        }
    }

    private enum Type {
        None,
        Stack,
        QuickMove
    }

    public enum Mode {
        SMART("Smart"),
        REGEAR("Regear");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return this.name;
        }
    }
}
