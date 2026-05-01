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

import java.util.concurrent.ThreadLocalRandom;

public class PlayerHalo implements Wrapper {
    private static final Identifier[] HALOS = new Identifier[]{
            Identifier.of("endorphins", "textures/halo/azusa.png"),
            Identifier.of("endorphins", "textures/halo/shiroko.png"),
            Identifier.of("endorphins", "textures/halo/iori.png"),
            Identifier.of("endorphins", "textures/halo/alice.png"),
            Identifier.of("endorphins", "textures/halo/hoshino.png"),
            Identifier.of("endorphins", "textures/halo/izuna.png"),
            Identifier.of("endorphins", "textures/halo/kayoko.png"),
            Identifier.of("endorphins", "textures/halo/reisa.png")
    };
    private static final Identifier CURRENT_HALO = HALOS[ThreadLocalRandom.current().nextInt(HALOS.length)];

    public static void render(Entity target, float size, float height, float bobAmount, float spinSpeed) {
        if (mc.world == null || mc.player == null || target == null) {
            return;
        }
        double tickDelta = Render3DUtil.getTickDelta();
        double tPosX = PlayerHalo.interpolate(target.prevX, target.getX(), tickDelta) - mc.gameRenderer.getCamera().getPos().x;
        double tPosY = PlayerHalo.interpolate(target.prevY, target.getY(), tickDelta) - mc.gameRenderer.getCamera().getPos().y;
        double tPosZ = PlayerHalo.interpolate(target.prevZ, target.getZ(), tickDelta) - mc.gameRenderer.getCamera().getPos().z;
        float age = (float)target.age + (float)tickDelta;
        float spin = (age * spinSpeed) % 360.0f;
        float bob = (float)Math.sin(age * 0.12f) * bobAmount;
        MatrixStack matrices = new MatrixStack();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        matrices.translate(tPosX, tPosY + target.getHeight() + height + bob, tPosZ);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
        PlayerHalo.drawQuad(matrices, CURRENT_HALO, size * 1.18f, 0.32f);
        PlayerHalo.drawQuad(matrices, CURRENT_HALO, size, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void renderOnEntity(MatrixStack matrices, Entity target, float size, float height, float bobAmount, float spinSpeed) {
        if (target == null) {
            return;
        }
        float tickDelta = Render3DUtil.getTickDelta();
        float age = (float)target.age + tickDelta;
        float spin = (age * spinSpeed) % 360.0f;
        float bob = (float)Math.sin(age * 0.12f) * bobAmount;
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        matrices.push();
        matrices.translate(0.0f, target.getHeight() + height + 0.22f + bob, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
        PlayerHalo.drawQuad(matrices, CURRENT_HALO, size * 1.18f, 0.32f);
        PlayerHalo.drawQuad(matrices, CURRENT_HALO, size, 1.0f);
        matrices.pop();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void drawQuad(MatrixStack matrices, Identifier texture, float size, float alpha) {
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        matrices.push();
        matrices.translate(0.0f, 0.0f, -0.01f);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        float half = size / 2.0f;
        buffer.vertex(matrix, -half, -half, 0.0f).texture(0.0f, 0.0f);
        buffer.vertex(matrix, half, -half, 0.0f).texture(1.0f, 0.0f);
        buffer.vertex(matrix, half, half, 0.0f).texture(1.0f, 1.0f);
        buffer.vertex(matrix, -half, half, 0.0f).texture(0.0f, 1.0f);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        matrices.pop();
    }

    private static double interpolate(double prev, double current, double delta) {
        return prev + (current - prev) * delta;
    }
}
