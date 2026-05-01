package dev.aicoder.core.impl.shaders;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.ladysnake.satin.api.managed.ManagedCoreShader;
import org.ladysnake.satin.api.managed.ShaderEffectManager;
import org.ladysnake.satin.api.managed.uniform.Uniform1f;
import org.ladysnake.satin.api.managed.uniform.Uniform2f;
import org.ladysnake.satin.api.managed.uniform.Uniform4f;

import java.awt.Color;

public class RoundedPanelProgram {
    public static final ManagedCoreShader ROUNDED_PANEL = ShaderEffectManager.getInstance()
            .manageCoreShader(Identifier.of("endorphins", "rounded_panel"), VertexFormats.POSITION);

    private Uniform2f uPos;
    private Uniform2f uSize;
    private Uniform1f radius;
    private Uniform1f strokeWidth;
    private Uniform1f softness;
    private Uniform1f blurRadius;
    private Uniform2f framebufferSize;
    private Uniform4f fillColor;
    private Uniform4f strokeColor;

    public RoundedPanelProgram() {
        setup();
    }

    public void setParameters(float x, float y, float width, float height, float panelRadius, float panelStrokeWidth, float panelSoftness, float panelBlurRadius, Color fill, Color stroke) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float scale = (float) mc.getWindow().getScaleFactor();
        float framebufferWidth = mc.getWindow().getFramebufferWidth();
        float framebufferHeight = mc.getWindow().getFramebufferHeight();
        float px = x * scale;
        float py = framebufferHeight - (y + height) * scale;

        uPos.set(px, py);
        uSize.set(width * scale, height * scale);
        radius.set(panelRadius * scale);
        strokeWidth.set(panelStrokeWidth * scale);
        softness.set(Math.max(0.75f, panelSoftness * scale));
        blurRadius.set(Math.max(0.0f, panelBlurRadius * scale));
        framebufferSize.set(framebufferWidth, framebufferHeight);
        fillColor.set(fill.getRed() / 255.0f, fill.getGreen() / 255.0f, fill.getBlue() / 255.0f, fill.getAlpha() / 255.0f);
        strokeColor.set(stroke.getRed() / 255.0f, stroke.getGreen() / 255.0f, stroke.getBlue() / 255.0f, stroke.getAlpha() / 255.0f);
    }

    public void use(int textureId) {
        RenderSystem.setShader(ROUNDED_PANEL::getProgram);
        RenderSystem.setShaderTexture(0, textureId);
    }

    private void setup() {
        uPos = ROUNDED_PANEL.findUniform2f("uPos");
        uSize = ROUNDED_PANEL.findUniform2f("uSize");
        radius = ROUNDED_PANEL.findUniform1f("radius");
        strokeWidth = ROUNDED_PANEL.findUniform1f("strokeWidth");
        softness = ROUNDED_PANEL.findUniform1f("softness");
        blurRadius = ROUNDED_PANEL.findUniform1f("blurRadius");
        framebufferSize = ROUNDED_PANEL.findUniform2f("framebufferSize");
        fillColor = ROUNDED_PANEL.findUniform4f("fillColor");
        strokeColor = ROUNDED_PANEL.findUniform4f("strokeColor");
    }
}
