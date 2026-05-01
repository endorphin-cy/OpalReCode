package dev.aicoder.mod.modules.impl.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.Render2DEvent;
import dev.aicoder.mod.gui.ClickGuiScreen;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.EnumSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

public class GUICharacter extends Module {
    public static GUICharacter INSTANCE;
    public final EnumSetting<CharacterType> character = this.add(new EnumSetting<CharacterType>("Character", CharacterType.Character1).injectTask(this::updateCharacterTexture));
    public final SliderSetting xOffset = this.add(new SliderSetting("XOffset", -20.0, -800.0, 800.0, 1.0));
    public final SliderSetting yOffset = this.add(new SliderSetting("YOffset", -20.0, -800.0, 800.0, 1.0));
    public final SliderSetting width = this.add(new SliderSetting("Width", 220.0, 64.0, 600.0, 1.0));
    public final SliderSetting height = this.add(new SliderSetting("Height", 320.0, 64.0, 900.0, 1.0));
    public final BooleanSetting showInChat = this.add(new BooleanSetting("ShowInChat", true));
    public final BooleanSetting showInInventory = this.add(new BooleanSetting("ShowInInventory", true));
    public final BooleanSetting showInEscape = this.add(new BooleanSetting("ShowInEscape", true));
    public final BooleanSetting showInClickGui = this.add(new BooleanSetting("ShowInClickGui", true));
    private Identifier characterTexture;

    public GUICharacter() {
        super("GUICharacter", Module.Category.Client);
        this.setChinese("GUI角色");
        INSTANCE = this;
        this.updateCharacterTexture();
    }

    @Override
    public void onEnable() {
        this.updateCharacterTexture();
    }

    @EventListener
    public void onRender2D(Render2DEvent event) {
        if (mc.currentScreen == null || this.characterTexture == null || !this.shouldRenderCurrentScreen()) {
            return;
        }
        DrawContext context = event.drawContext;
        CharacterType selected = this.character.getValue();
        float maxWidth = this.width.getValueFloat();
        float maxHeight = this.height.getValueFloat();
        float aspect = (float)selected.textureWidth / (float)selected.textureHeight;
        float drawWidth = maxWidth;
        float drawHeight = drawWidth / aspect;
        if (drawHeight > maxHeight) {
            drawHeight = maxHeight;
            drawWidth = drawHeight * aspect;
        }
        float x = context.getScaledWindowWidth() - drawWidth + this.xOffset.getValueFloat();
        float y = context.getScaledWindowHeight() - drawHeight + this.yOffset.getValueFloat();
        this.drawTexture(context.getMatrices(), this.characterTexture, x, y, drawWidth, drawHeight);
    }

    private boolean shouldRenderCurrentScreen() {
        if (this.showInClickGui.getValue() && mc.currentScreen instanceof ClickGuiScreen) {
            return true;
        }
        if (this.showInChat.getValue() && mc.currentScreen instanceof ChatScreen) {
            return true;
        }
        if (this.showInInventory.getValue() && mc.currentScreen instanceof InventoryScreen) {
            return true;
        }
        return this.showInEscape.getValue() && mc.currentScreen instanceof GameMenuScreen;
    }

    private void updateCharacterTexture() {
        this.characterTexture = Identifier.of("endorphins", "textures/character/" + this.character.getValue().fileName);
    }

    private void drawTexture(MatrixStack matrices, Identifier texture, float x, float y, float width, float height) {
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, texture);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(matrix, x, y + height, 0.0f).texture(0.0f, 1.0f);
        buffer.vertex(matrix, x + width, y + height, 0.0f).texture(1.0f, 1.0f);
        buffer.vertex(matrix, x + width, y, 0.0f).texture(1.0f, 0.0f);
        buffer.vertex(matrix, x, y, 0.0f).texture(0.0f, 0.0f);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.disableBlend();
    }

    public enum CharacterType {
        Character1("character_1.png", 621, 696),
        Character2("character_2.png", 821, 684),
        Character3("character_3.png", 590, 1591),
        Character4("character_4.png", 814, 1080),
        Character5("character_5.png", 1012, 1622),
        Character7("character_7.png", 544, 608),
        Character9("character_9.png", 616, 606),
        Character10("character_10.png", 370, 692);

        private final String fileName;
        private final int textureWidth;
        private final int textureHeight;

        CharacterType(String fileName, int textureWidth, int textureHeight) {
            this.fileName = fileName;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
        }
    }
}
