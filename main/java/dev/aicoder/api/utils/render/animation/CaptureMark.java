package dev.aicoder.api.utils.render.animation;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.aicoder.api.utils.Wrapper;
import dev.aicoder.api.utils.render.Render3DUtil;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class CaptureMark implements Wrapper {
    private static float espValue = 1f, prevEspValue;
    private static float espSpeed = 1f;
    private static boolean flipSpeed;
    private static final Identifier capture = Identifier.of("endorphins", "textures/hud/elements/capture.png");

    public static void render(Entity target) {
        if (mc.world == null || mc.player == null || target == null) {
            return;
        }

        double tickDelta = Render3DUtil.getTickDelta();
        double tPosX = interpolate(target.lastRenderX, target.getX(), tickDelta) - mc.gameRenderer.getCamera().getPos().x;
        double tPosY = interpolate(target.lastRenderY, target.getY(), tickDelta) - mc.gameRenderer.getCamera().getPos().y;
        double tPosZ = interpolate(target.lastRenderZ, target.getZ(), tickDelta) - mc.gameRenderer.getCamera().getPos().z;

        MatrixStack matrices = new MatrixStack();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(mc.gameRenderer.getCamera().getPitch()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(mc.gameRenderer.getCamera().getYaw() + 180.0F));
        matrices.translate(tPosX, (tPosY + target.getEyeHeight(target.getPose()) / 2f), tPosZ);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-mc.gameRenderer.getCamera().getYaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(mc.gameRenderer.getCamera().getPitch()));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(interpolateFloat(prevEspValue, espValue, tickDelta)));
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        RenderSystem.setShaderTexture(0, capture);
        matrices.translate(-0.75, -0.75, -0.01);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(matrix, 0, 1.5f, 0).texture(0f, 1f);
        buffer.vertex(matrix, 1.5f, 1.5f, 0).texture(1f, 1f);
        buffer.vertex(matrix, 1.5f, 0, 0).texture(1f, 0f);
        buffer.vertex(matrix, 0, 0, 0).texture(0f, 0f);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void tick() {
        prevEspValue = espValue;
        espValue += espSpeed;
        if (espSpeed > 25) flipSpeed = true;
        if (espSpeed < -25) flipSpeed = false;
        espSpeed = flipSpeed ? espSpeed - 0.5f : espSpeed + 0.5f;
    }

    private static double interpolate(double prev, double current, double delta) {
        return prev + (current - prev) * delta;
    }

    private static float interpolateFloat(float prev, float current, double delta) {
        return prev + (current - prev) * (float) delta;
    }
}