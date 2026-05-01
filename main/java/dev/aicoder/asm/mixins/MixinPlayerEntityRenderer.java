package dev.aicoder.asm.mixins;

import dev.aicoder.api.utils.render.animation.PlayerHalo;
import dev.aicoder.mod.modules.impl.render.TargetESP;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public class MixinPlayerEntityRenderer {
    @Inject(method = {"render*"}, at = {@At("TAIL")})
    private void renderHalo(AbstractClientPlayerEntity player, float entityYaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (TargetESP.INSTANCE == null || !TargetESP.INSTANCE.isOn() || !TargetESP.INSTANCE.halo.getValue()) {
            return;
        }
        if (player != TargetESP.mc.player && !TargetESP.INSTANCE.players.getValue()) {
            return;
        }
        if (player == TargetESP.mc.player && TargetESP.mc.options.getPerspective().isFirstPerson()) {
            return;
        }
        PlayerHalo.renderOnEntity(matrices, player, TargetESP.INSTANCE.haloSize.getValueFloat(), TargetESP.INSTANCE.haloHeight.getValueFloat(), TargetESP.INSTANCE.haloBob.getValueFloat(), TargetESP.INSTANCE.haloSpinSpeed.getValueFloat());
    }
}
