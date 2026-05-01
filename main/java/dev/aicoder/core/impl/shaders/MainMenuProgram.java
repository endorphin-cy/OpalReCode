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

public class MainMenuProgram {
    private Uniform1f Time;
    private Uniform2f uSize;
    private Uniform4f color;
    public static float time_ = 10000f;

    public static final ManagedCoreShader MAIN_MENU = ShaderEffectManager.getInstance()
            .manageCoreShader(Identifier.of("endorphins", "mainmenu"), VertexFormats.POSITION);

    public MainMenuProgram() {
        setup();
    }

    public void setParameters(float x, float y, float width, float height) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float i = (float) mc.getWindow().getScaleFactor();
        this.uSize.set(width * i, height * i);
        time_ += (float) (0.55 * deltaTime());
        this.Time.set((float) time_);
    }

    public static float deltaTime() {
        float fps = MinecraftClient.getInstance().getCurrentFps();
        return fps > 5 ? (1f / fps) : 0.016f;
    }

    public void use() {
        RenderSystem.setShader(MAIN_MENU::getProgram);
    }

    protected void setup() {
        uSize = MAIN_MENU.findUniform2f("uSize");
        Time = MAIN_MENU.findUniform1f("Time");
        color = MAIN_MENU.findUniform4f("color");
    }
}
