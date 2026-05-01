package dev.aicoder.mod.modules.impl.combat;

import dev.aicoder.Endorphins;
import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.PacketEvent;
import dev.aicoder.api.events.impl.UpdateEvent;
import dev.aicoder.api.utils.math.Timer;
import dev.aicoder.api.utils.player.EntityUtil;
import dev.aicoder.api.utils.player.MovementUtil;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;

public class AntiSlowFalling extends Module {
    public static AntiSlowFalling INSTANCE;

    private final BooleanSetting slowFallingCheck = this.add(new BooleanSetting("SlowFallingCheck", false));
    private final SliderSetting yMove = this.add(new SliderSetting("YMove", 0.01, 0.0, 1.0, 0.01, slowFallingCheck::getValue));
    private final SliderSetting jumpTick = this.add(new SliderSetting("JumpTick", 0, 0, 500, 1, slowFallingCheck::getValue));
    private final BooleanSetting excludeWater = this.add(new BooleanSetting("ExcludeWater", true, slowFallingCheck::getValue));
    private final BooleanSetting noFallFlying = this.add(new BooleanSetting("NoFallFlying", true, slowFallingCheck::getValue));
    private final BooleanSetting noWeb = this.add(new BooleanSetting("NoWeb", true, slowFallingCheck::getValue));

    private final BooleanSetting springBack = this.add(new BooleanSetting("SpringBack", false, slowFallingCheck::getValue));
    private final SliderSetting backDelay = this.add(new SliderSetting("BackDelay", 1, 1, 20, 1, () -> slowFallingCheck.getValue() && springBack.getValue()));
    private final SliderSetting springBackThreshold = this.add(new SliderSetting("SBThreshold", 2, 1, 10, 1, () -> slowFallingCheck.getValue() && springBack.getValue()));
    private final SliderSetting springBackWindow = this.add(new SliderSetting("SBWindow", 1.0, 0.5, 5.0, 0.1, () -> slowFallingCheck.getValue() && springBack.getValue()));

    private final Timer jumpTimer = new Timer();
    private final Timer springBackPacketTimer = new Timer();
    private final Timer sneakTimer = new Timer();

    private int springBackPacketCount = 0;
    private boolean isSneakingForSpringBack = false;
    private boolean shouldSneakForSpringBack = false;
    private SpringBackState springBackState = SpringBackState.IDLE;
    private int sneakStartTick = 0;

    public AntiSlowFalling() {
        super("AntiSlowFalling", Module.Category.Combat);
        this.setChinese("反缓降");
        INSTANCE = this;
    }

    @EventListener
    public void onUpdate(UpdateEvent event) {
        if (Module.nullCheck() || !slowFallingCheck.getValue()) {
            return;
        }

        handleSpringBackState();

        if (!jumpTimer.passedMs(jumpTick.getValue())) {
            return;
        }
        if (!mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)) {
            return;
        }
        if (mc.player.isSpectator()) {
            return;
        }
        if (!EntityUtil.isInsideBlock()) {
            return;
        }
        if (excludeWater.getValue() && mc.player.isTouchingWater()) {
            return;
        }
        if (noFallFlying.getValue() && shouldSkipForFallFlying()) {
            return;
        }
        if (noWeb.getValue() && isInWeb()) {
            return;
        }

        if (mc.player.isOnGround() && mc.player.fallDistance <= 0.0f) {
            MovementUtil.setMotionY(yMove.getValue());
            jumpTimer.reset();
        }
    }

    @EventListener
    public void onPacketReceive(PacketEvent.Receive event) {
        if (!slowFallingCheck.getValue() || !springBack.getValue()) {
            return;
        }
        if (event.getPacket() instanceof PlayerPositionLookS2CPacket) {
            handlePositionCorrection();
        }
    }

    private void handlePositionCorrection() {
        if (mc.player == null || mc.world == null) {
            return;
        }
        if (!EntityUtil.isInsideBlock() || !mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)) {
            springBackPacketCount = 0;
            return;
        }
        if (excludeWater.getValue() && mc.player.isTouchingWater()) {
            return;
        }
        if (noFallFlying.getValue() && shouldSkipForFallFlying()) {
            return;
        }
        if (noWeb.getValue() && isInWeb()) {
            return;
        }

        if (springBackPacketCount == 0) {
            springBackPacketTimer.reset();
        }

        springBackPacketCount++;
        if (springBackPacketCount >= springBackThreshold.getValueInt()
                && !springBackPacketTimer.passedMs(springBackWindow.getValue() * 1000.0)) {
            shouldSneakForSpringBack = true;
            springBackPacketCount = 0;
        }
    }

    private void handleSpringBackState() {
        if (!slowFallingCheck.getValue() || !springBack.getValue()) {
            resetSpringBackState();
            return;
        }
        if (mc.player == null) {
            resetSpringBackState();
            return;
        }

        switch (springBackState) {
            case IDLE -> {
                if (shouldSneakForSpringBack) {
                    mc.options.sneakKey.setPressed(true);
                    isSneakingForSpringBack = true;
                    sneakStartTick = mc.player.age;
                    sneakTimer.reset();
                    springBackState = SpringBackState.SNEAKING;
                    shouldSneakForSpringBack = false;
                }
            }
            case SNEAKING -> {
                int ticksSneaking = mc.player.age - sneakStartTick;
                if (ticksSneaking >= backDelay.getValueInt()) {
                    mc.options.sneakKey.setPressed(false);
                    isSneakingForSpringBack = false;
                    springBackState = SpringBackState.RELEASING;
                    sneakTimer.reset();
                }
            }
            case RELEASING -> {
                if (sneakTimer.passedMs(100.0)) {
                    springBackState = SpringBackState.IDLE;
                }
            }
        }

        if (springBackPacketCount > 0 && springBackPacketTimer.passedMs(springBackWindow.getValue() * 1000.0)) {
            springBackPacketCount = 0;
        }
    }

    private boolean shouldSkipForFallFlying() {
        boolean wearingElytra = false;
        for (ItemStack stack : mc.player.getArmorItems()) {
            if (stack.getItem() == Items.ELYTRA) {
                wearingElytra = true;
                break;
            }
        }
        return mc.player.isFallFlying() || wearingElytra;
    }

    private boolean isInWeb() {
        return Endorphins.PLAYER.isInWeb(mc.player)
                || mc.world.getBlockState(EntityUtil.getPlayerPos(true)).getBlock() == Blocks.COBWEB;
    }

    private void resetSpringBackState() {
        if (isSneakingForSpringBack && mc.player != null) {
            mc.options.sneakKey.setPressed(false);
        }
        springBackState = SpringBackState.IDLE;
        isSneakingForSpringBack = false;
        shouldSneakForSpringBack = false;
        springBackPacketCount = 0;
    }

    @Override
    public void onDisable() {
        resetSpringBackState();
    }

    @Override
    public void onEnable() {
        resetSpringBackState();
    }

    private enum SpringBackState {
        IDLE,
        SNEAKING,
        RELEASING
    }
}
