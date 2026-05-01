package dev.aicoder.api.utils.nanovg;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.nanovg.NanoVG.*;

public final class NanoVGContext {
    private static long context;
    private static boolean initAttempted;
    private static boolean available;
    private static boolean frameActive;
    private static final Map<String, Integer> IMAGE_CACHE = new HashMap<>();
    private static final Map<String, Integer> FONT_CACHE = new HashMap<>();
    private static final Map<String, ByteBuffer> BUFFER_CACHE = new HashMap<>();
    private static final int[] LAST_ACTIVE_TEXTURE = new int[1];
    private static final int[] LAST_PROGRAM = new int[1];
    private static final int[] LAST_TEXTURE = new int[1];
    private static final int[] LAST_SAMPLER = new int[1];
    private static final int[] LAST_ARRAY_BUFFER = new int[1];
    private static final int[] LAST_VERTEX_ARRAY = new int[1];
    private static final int[] LAST_POLYGON_MODE = new int[2];
    private static final int[] LAST_VIEWPORT = new int[4];
    private static final int[] LAST_SCISSOR_BOX = new int[4];
    private static final int[] LAST_BLEND_SRC_RGB = new int[1];
    private static final int[] LAST_BLEND_DST_RGB = new int[1];
    private static final int[] LAST_BLEND_SRC_ALPHA = new int[1];
    private static final int[] LAST_BLEND_DST_ALPHA = new int[1];
    private static final int[] LAST_BLEND_EQUATION_RGB = new int[1];
    private static final int[] LAST_BLEND_EQUATION_ALPHA = new int[1];
    private static boolean lastEnableBlend;
    private static boolean lastEnableCullFace;
    private static boolean lastEnableDepthTest;
    private static boolean lastEnableStencilTest;
    private static boolean lastEnableScissorTest;
    private static boolean lastEnablePrimitiveRestart;
    private static boolean lastDepthMask;
    private static int glVersion = -1;

    private NanoVGContext() {
    }

    public static void ensureContext() {
        if (context != 0L) {
            return;
        }
        if (initAttempted && !available) {
            throw new IllegalStateException("NanoVG backend is unavailable");
        }
        initAttempted = true;
        context = NanoVGGL3.nvgCreate(0);
        if (context == 0L) {
            available = false;
            throw new IllegalStateException("Failed to create NanoVG context");
        }
        available = true;
    }

    public static long getContext() {
        ensureContext();
        return context;
    }

    public static boolean isAvailable() {
        if (available && context != 0L) {
            return true;
        }
        if (initAttempted && !available) {
            return false;
        }
        try {
            ensureContext();
            return true;
        } catch (Throwable ignored) {
            available = false;
            return false;
        }
    }

    public static boolean isFrameActive() {
        return frameActive && available && context != 0L;
    }

    public static void beginFrame(float width, float height, float pixelRatio) {
        ensureContext();
        setupGLVersion();
        prepareRenderState();
        NanoVG.nvgReset(context);
        NanoVG.nvgBeginFrame(context, width, height, pixelRatio);
        frameActive = true;
    }

    public static void endFrame() {
        try {
            if (context != 0L) {
                NanoVG.nvgEndFrame(context);
            }
        } finally {
            frameActive = false;
            restoreRenderState();
        }
    }

    public static int getImage(String resourcePath) {
        ensureContext();
        return IMAGE_CACHE.computeIfAbsent(resourcePath, NanoVGContext::loadImage);
    }

    public static int getImageFromFile(String filePath) {
        ensureContext();
        return IMAGE_CACHE.computeIfAbsent("file:" + filePath, unused -> loadImage(filePath));
    }

    public static int getRegularFont() {
        return getFont("regular", "assets/minecraft/font/font.ttf");
    }

    public static int getBoldFont() {
        return getFont("bold", "assets/minecraft/font/font.ttf");
    }

    public static int getFontByPath(String key, String path) {
        return getFont(key, path);
    }

    private static int getFont(String key, String resourcePath) {
        ensureContext();
        return FONT_CACHE.computeIfAbsent(key, unused -> {
            ByteBuffer data = getBuffer(resourcePath);
            int id = nvgCreateFontMem(context, key, data, false);
            if (id == -1) {
                throw new IllegalStateException("Failed to load NanoVG font: " + resourcePath);
            }
            return id;
        });
    }

    private static int loadImage(String resourcePath) {
        ByteBuffer data = getBuffer(resourcePath);
        int id = nvgCreateImageMem(context, 0, data);
        if (id == 0) {
            throw new IllegalStateException("Failed to load NanoVG image: " + resourcePath);
        }
        return id;
    }

    private static ByteBuffer getBuffer(String resourcePath) {
        return BUFFER_CACHE.computeIfAbsent(resourcePath, path -> {
            try {
                if (Files.exists(Path.of(path))) {
                    byte[] bytes = Files.readAllBytes(Path.of(path));
                    ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
                    buffer.put(bytes).flip();
                    return buffer;
                }
                try (InputStream stream = NanoVGContext.class.getClassLoader().getResourceAsStream(path)) {
                    if (stream == null) {
                        throw new IllegalArgumentException("Resource not found: " + path);
                    }
                    byte[] bytes = stream.readAllBytes();
                    ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
                    buffer.put(bytes).flip();
                    return buffer;
                }
            } catch (IOException e) {
                throw new RuntimeException("Failed to read resource: " + path, e);
            }
        });
    }

    public static NVGColor color(Color color, NVGColor nvgColor) {
        return nvgRGBA((byte) color.getRed(), (byte) color.getGreen(), (byte) color.getBlue(), (byte) color.getAlpha(), nvgColor);
    }

    private static void restoreRenderState() {
        GL20.glUseProgram(LAST_PROGRAM[0]);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, LAST_TEXTURE[0]);
        if (glVersion >= 330 || GL.getCapabilities().GL_ARB_sampler_objects) {
            GL33.glBindSampler(0, LAST_SAMPLER[0]);
        }
        GL13.glActiveTexture(LAST_ACTIVE_TEXTURE[0]);
        GL30.glBindVertexArray(LAST_VERTEX_ARRAY[0]);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, LAST_ARRAY_BUFFER[0]);
        GL20.glBlendEquationSeparate(LAST_BLEND_EQUATION_RGB[0], LAST_BLEND_EQUATION_ALPHA[0]);
        GL14.glBlendFuncSeparate(LAST_BLEND_SRC_RGB[0], LAST_BLEND_DST_RGB[0], LAST_BLEND_SRC_ALPHA[0], LAST_BLEND_DST_ALPHA[0]);
        setGlState(GL11.GL_BLEND, lastEnableBlend);
        setGlState(GL11.GL_CULL_FACE, lastEnableCullFace);
        setGlState(GL11.GL_DEPTH_TEST, lastEnableDepthTest);
        setGlState(GL11.GL_STENCIL_TEST, lastEnableStencilTest);
        setGlState(GL11.GL_SCISSOR_TEST, lastEnableScissorTest);
        if (glVersion >= 310) {
            setGlState(GL31.GL_PRIMITIVE_RESTART, lastEnablePrimitiveRestart);
        }
        if (glVersion >= 200) {
            GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, LAST_POLYGON_MODE[0]);
        }
        GL11.glViewport(LAST_VIEWPORT[0], LAST_VIEWPORT[1], LAST_VIEWPORT[2], LAST_VIEWPORT[3]);
        GL11.glScissor(LAST_SCISSOR_BOX[0], LAST_SCISSOR_BOX[1], LAST_SCISSOR_BOX[2], LAST_SCISSOR_BOX[3]);
        GL11.glDepthMask(lastDepthMask);
    }

    private static void prepareRenderState() {
        MinecraftClient mc = MinecraftClient.getInstance();
        saveRenderState();
        mc.getFramebuffer().beginWrite(false);
        RenderSystem.viewport(0, 0, mc.getWindow().getFramebufferWidth(), mc.getWindow().getFramebufferHeight());
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glColorMask(true, true, true, true);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
    }

    private static void setupGLVersion() {
        if (glVersion != -1) {
            return;
        }
        int[] major = new int[1];
        int[] minor = new int[1];
        GL11.glGetIntegerv(GL30.GL_MAJOR_VERSION, major);
        GL11.glGetIntegerv(GL30.GL_MINOR_VERSION, minor);
        glVersion = major[0] * 100 + minor[0] * 10;
    }

    private static void saveRenderState() {
        GL11.glGetIntegerv(GL13.GL_ACTIVE_TEXTURE, LAST_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glGetIntegerv(GL20.GL_CURRENT_PROGRAM, LAST_PROGRAM);
        GL11.glGetIntegerv(GL11.GL_TEXTURE_BINDING_2D, LAST_TEXTURE);
        if (glVersion >= 330 || GL.getCapabilities().GL_ARB_sampler_objects) {
            GL11.glGetIntegerv(GL33.GL_SAMPLER_BINDING, LAST_SAMPLER);
        }
        GL11.glGetIntegerv(GL15.GL_ARRAY_BUFFER_BINDING, LAST_ARRAY_BUFFER);
        GL11.glGetIntegerv(GL30.GL_VERTEX_ARRAY_BINDING, LAST_VERTEX_ARRAY);
        if (glVersion >= 200) {
            GL11.glGetIntegerv(GL11.GL_POLYGON_MODE, LAST_POLYGON_MODE);
        }
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, LAST_VIEWPORT);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, LAST_SCISSOR_BOX);
        GL11.glGetIntegerv(GL14.GL_BLEND_SRC_RGB, LAST_BLEND_SRC_RGB);
        GL11.glGetIntegerv(GL14.GL_BLEND_DST_RGB, LAST_BLEND_DST_RGB);
        GL11.glGetIntegerv(GL14.GL_BLEND_SRC_ALPHA, LAST_BLEND_SRC_ALPHA);
        GL11.glGetIntegerv(GL14.GL_BLEND_DST_ALPHA, LAST_BLEND_DST_ALPHA);
        GL11.glGetIntegerv(GL20.GL_BLEND_EQUATION_RGB, LAST_BLEND_EQUATION_RGB);
        GL11.glGetIntegerv(GL20.GL_BLEND_EQUATION_ALPHA, LAST_BLEND_EQUATION_ALPHA);
        lastEnableBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        lastEnableCullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        lastEnableDepthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        lastEnableStencilTest = GL11.glIsEnabled(GL11.GL_STENCIL_TEST);
        lastEnableScissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        if (glVersion >= 310) {
            lastEnablePrimitiveRestart = GL11.glIsEnabled(GL31.GL_PRIMITIVE_RESTART);
        }
        lastDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
    }

    private static void setGlState(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}
