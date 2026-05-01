package dev.aicoder.core.impl.shaders;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public class RenderShaderUtil {
    private static final MinecraftClient MC = MinecraftClient.getInstance();
    public static MainMenuProgram MAIN_MENU_PROGRAM;
    public static RoundedPanelProgram ROUNDED_PANEL_PROGRAM;
    private static SimpleFramebuffer roundedPanelCapture;

    public static void setupRender() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void drawMainMenuShader(MatrixStack matrices, float x, float y, float width, float height) {
        BufferBuilder bb = preShaderDraw(matrices, x, y, width, height);
        MAIN_MENU_PROGRAM.setParameters(x, y, width, height);
        MAIN_MENU_PROGRAM.use();
        BufferRenderer.drawWithGlobalProgram(bb.end());
        endRender();
    }

    public static void drawRoundedPanelShader(MatrixStack matrices, float x, float y, float width, float height, float radius, float strokeWidth, float softness, float blurRadius, int textureId, java.awt.Color fill, java.awt.Color stroke) {
        BufferBuilder bb = preShaderDraw(matrices, x, y, width, height);
        ROUNDED_PANEL_PROGRAM.setParameters(x, y, width, height, radius, strokeWidth, softness, blurRadius, fill, stroke);
        ROUNDED_PANEL_PROGRAM.use(textureId);
        BufferRenderer.drawWithGlobalProgram(bb.end());
        endRender();
    }

    public static int captureMainFramebufferTexture() {
        Framebuffer main = MC.getFramebuffer();
        if (main == null) {
            return 0;
        }
        ensureRoundedPanelCapture(main.textureWidth, main.textureHeight);
        roundedPanelCapture.setTexFilter(9729);
        GlStateManager._glBindFramebuffer(36008, main.fbo);
        GlStateManager._glBindFramebuffer(36009, roundedPanelCapture.fbo);
        GlStateManager._glBlitFrameBuffer(
                0,
                0,
                main.textureWidth,
                main.textureHeight,
                0,
                0,
                roundedPanelCapture.textureWidth,
                roundedPanelCapture.textureHeight,
                16384,
                9729
        );
        main.beginWrite(false);
        return roundedPanelCapture.getColorAttachment();
    }

    private static void ensureRoundedPanelCapture(int width, int height) {
        if (roundedPanelCapture == null) {
            roundedPanelCapture = new SimpleFramebuffer(width, height, false, MinecraftClient.IS_SYSTEM_MAC);
            roundedPanelCapture.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
            roundedPanelCapture.setTexFilter(9729);
            return;
        }
        if (roundedPanelCapture.textureWidth != width || roundedPanelCapture.textureHeight != height) {
            roundedPanelCapture.resize(width, height, MinecraftClient.IS_SYSTEM_MAC);
            roundedPanelCapture.setTexFilter(9729);
        }
    }

    public static BufferBuilder preShaderDraw(MatrixStack matrices, float x, float y, float width, float height) {
        setupRender();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
        setRectanglePoints(buffer, matrix, x, y, x + width, y + height);
        return buffer;
    }

    public static void setRectanglePoints(BufferBuilder buffer, Matrix4f matrix, float x, float y, float x1, float y1) {
        buffer.vertex(matrix, x, y, 0);
        buffer.vertex(matrix, x, y1, 0);
        buffer.vertex(matrix, x1, y1, 0);
        buffer.vertex(matrix, x1, y, 0);
    }

    public static void endRender() {
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void initShaders() {
        MAIN_MENU_PROGRAM = new MainMenuProgram();
        ROUNDED_PANEL_PROGRAM = new RoundedPanelProgram();
    }
}
