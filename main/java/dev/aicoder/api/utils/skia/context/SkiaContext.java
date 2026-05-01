package dev.aicoder.api.utils.skia.context;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.humbleui.skija.BackendRenderTarget;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ColorSpace;
import io.github.humbleui.skija.DirectContext;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.skija.SurfaceColorFormat;
import io.github.humbleui.skija.SurfaceOrigin;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL33;

import java.util.function.Consumer;

public class SkiaContext {
    private static DirectContext context;
    private static Surface surface;
    private static BackendRenderTarget renderTarget;
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static int lastFramebufferId = -1;

    public static Canvas getCanvas() {
        return surface != null ? surface.getCanvas() : null;
    }

    public static DirectContext getContext() {
        return context;
    }

    public static void createSurface(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        int framebufferId;
        try {
            framebufferId = MinecraftClient.getInstance().getFramebuffer().fbo;
        } catch (Throwable throwable) {
            return;
        }

        if (surface != null && renderTarget != null && width == lastWidth && height == lastHeight && framebufferId == lastFramebufferId) {
            return;
        }

        if (context == null) {
            context = DirectContext.makeGL();
        }

        if (surface != null) {
            surface.close();
            surface = null;
        }
        if (renderTarget != null) {
            renderTarget.close();
            renderTarget = null;
        }

        renderTarget = BackendRenderTarget.makeGL(width, height, 0, 8, framebufferId, GL11.GL_RGBA8);
        surface = Surface.wrapBackendRenderTarget(context, renderTarget, SurfaceOrigin.BOTTOM_LEFT, SurfaceColorFormat.RGBA_8888, ColorSpace.getSRGB());
        lastWidth = width;
        lastHeight = height;
        lastFramebufferId = framebufferId;
    }

    public static void draw(Consumer<Canvas> drawingLogic) {
        if (context == null || surface == null) {
            return;
        }

        RenderSystem.pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        RenderSystem.pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        RenderSystem.pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        RenderSystem.pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
        context.resetGLAll();

        Canvas canvas = getCanvas();
        if (canvas == null) {
            return;
        }

        drawingLogic.accept(canvas);
        context.flush();

        GL33.glBindSampler(0, 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
    }
}
