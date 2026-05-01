package dev.aicoder.mod.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.aicoder.core.impl.FontManager;
import dev.aicoder.core.impl.shaders.RenderShaderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public class MainMenu extends Screen {
    private static final float ButtonHeight = 2.0f;
    private static final float ButtonWidth = 100.0f;
    private static final float ButtonSpacing = 30.0f;
    private static final float ClickAreaHeight = 40.0f;
    private static final Color TextColor = new Color(255, 255, 255, 255);
    private static final Color HoverColor = new Color(255, 255, 0, 255);
    private static final String[] ButtonTexts = {"Single", "Multi", "Settings", "Exit"};
    private static final String[] ButtonIcons = {"S", "M", "O", "X"};
    private final float[] buttonScales = {1.0f, 1.0f, 1.0f, 1.0f};

    public MainMenu() {
        super(Text.translatable("narrator.screen.title"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        RenderShaderUtil.drawMainMenuShader(context.getMatrices(), 0, 0, this.client.getWindow().getScaledWidth(), this.client.getWindow().getScaledHeight());
        float totalWidth = ButtonWidth * ButtonTexts.length + ButtonSpacing * (ButtonTexts.length - 1);
        float startX = (this.width - totalWidth) / 2;
        float y = this.height - 100.0f;
        updateButtonScales(startX, y - ClickAreaHeight/2 + ButtonHeight/2, mouseX, mouseY, delta);
        for (int i = 0; i < ButtonTexts.length; i++) {
            float x = startX + i * (ButtonWidth + ButtonSpacing);
            renderLineButton(context, x, y, mouseX, mouseY, ButtonIcons[i], ButtonTexts[i], buttonScales[i]);
        }
        RenderSystem.disableBlend();
    }

    private void updateButtonScales(float startX, float y, int mouseX, int mouseY, float delta) {
        float scaleSpeed = 0.1f;
        float targetScale = 1.2f;

        for (int i = 0; i < ButtonTexts.length; i++) {
            float x = startX + i * (ButtonWidth + ButtonSpacing);
            boolean isHovered = isMouseHoveringRect(x, y, ButtonWidth, ClickAreaHeight, mouseX, mouseY);
            if (isHovered) {
                buttonScales[i] = Math.min(buttonScales[i] + scaleSpeed * delta * 20, targetScale);
            } else {
                buttonScales[i] = Math.max(buttonScales[i] - scaleSpeed * delta * 20, 1.0f);
            }
        }
    }

    private void renderLineButton(DrawContext drawContext, float x, float y, int mouseX, int mouseY, String iconChar, String text, float scale) {
        boolean isHovered = isMouseHoveringRect(x, y - ClickAreaHeight/2 + ButtonHeight/2, ButtonWidth, ClickAreaHeight, mouseX, mouseY);
        Color lineColor = isHovered ? HoverColor : TextColor;
        MatrixStack matrices = drawContext.getMatrices();
        matrices.push();
        if (scale > 1.0f) {
            float centerX = x + ButtonWidth / 2f;
            float centerY = y + ButtonHeight / 2f;
            matrices.translate(centerX, centerY, 0);
            matrices.scale(scale, scale, 1.0f);
            matrices.translate(-centerX, -centerY, 0);
        }
        drawContext.fill((int) x, (int) y, (int) (x + ButtonWidth), (int) (y + ButtonHeight), lineColor.getRGB());
        if (FontManager.icon != null) {
            float iconX = x + (ButtonWidth - FontManager.icon.getWidth(iconChar)) / 2f;
            float iconY = y - FontManager.icon.getFontHeight() - 5.0f;
            Color iconColor = isHovered ? HoverColor : TextColor;
            FontManager.icon.drawString(matrices, iconChar, iconX, iconY, iconColor.getRGB(), false);
        }
        float textWidth = FontManager.ui.getWidth(text);
        float textX = x + (ButtonWidth - textWidth) / 2f;
        float textY = y + ButtonHeight + 5.0f;
        Color textColor = isHovered ? HoverColor : TextColor;
        FontManager.ui.drawString(matrices, text, textX, textY, textColor.getRGB(), false);
        matrices.pop();
    }

    public boolean isMouseHoveringRect(double x, double y, double w, double h, double mouseX, double mouseY) {
        return mouseX >= x && mouseY >= y && mouseX <= x + w && mouseY <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;
        float totalWidth = ButtonWidth * ButtonTexts.length + ButtonSpacing * (ButtonTexts.length - 1);
        float startX = (this.width - totalWidth) / 2;
        float y = this.height - 100.0f;
        for (int i = 0; i < ButtonTexts.length; i++) {
            float xPos = startX + i * (ButtonWidth + ButtonSpacing);
            if (isMouseHoveringRect(xPos, y - ClickAreaHeight/2 + ButtonHeight/2, ButtonWidth, ClickAreaHeight, mouseX, mouseY)) {
                ButtonClick(i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void ButtonClick(int buttonIndex) {
        switch (buttonIndex) {
            case 0:
                if (this.client != null) {
                    this.client.setScreen(new SelectWorldScreen(this));
                }
                break;
            case 1:
                if (this.client != null && this.client.options != null) {
                    if (!this.client.options.skipMultiplayerWarning) {
                        this.client.options.skipMultiplayerWarning = true;
                        this.client.options.write();
                    }
                    this.client.setScreen(new MultiplayerScreen(this));
                }
                break;
            case 2:
                if (this.client != null && this.client.options != null) {
                    this.client.setScreen(new OptionsScreen(this, this.client.options));
                }
                break;
            case 3:
                if (this.client != null) {
                    this.client.stop();
                }
                break;
        }
    }
}
