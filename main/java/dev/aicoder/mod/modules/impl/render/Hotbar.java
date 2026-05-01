package dev.aicoder.mod.modules.impl.render;

import dev.aicoder.api.utils.render.Render2DUtil;
import dev.aicoder.core.impl.FontManager;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.ColorSetting;
import dev.aicoder.mod.modules.settings.impl.EnumSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.awt.Color;

public class Hotbar extends Module {
    public static Hotbar INSTANCE;
    public final EnumSetting<LeftHandMode> leftHandMode = this.add(new EnumSetting<>("LeftHandMode", LeftHandMode.Merged));
    public final SliderSetting round = this.add(new SliderSetting("Round", 2.0, 0.0, 10.0, 0.1));
    public final ColorSetting backgroundColor = this.add(new ColorSetting("BackgroundColor", new Color(0x7C2F2F2F, true)));
    public final ColorSetting selectedColor = this.add(new ColorSetting("SelectedColor", new Color(0x7C151515, true)));
    public final BooleanSetting renderItems = this.add(new BooleanSetting("RenderItems", true));
    public final BooleanSetting renderXp = this.add(new BooleanSetting("RenderXp", true));

    public enum LeftHandMode {
        Merged, Separately
    }

    public Hotbar() {
        super("Hotbar", Module.Category.Render);
        this.setChinese("物品栏");
        INSTANCE = this;
    }

    @Override
    public void onRender2D(DrawContext context, float tickDelta) {
        if (nullCheck()) {
            return;
        }

        PlayerEntity player = mc.player;
        MatrixStack matrices = context.getMatrices();
        int centerX = mc.getWindow().getScaledWidth() / 2;
        int screenHeight = mc.getWindow().getScaledHeight();

        renderHotbarBackground(matrices, centerX, screenHeight, player);

        if (renderItems.getValue()) {
            renderHotbarItems(context, centerX, screenHeight, player);
        }

        if (renderXp.getValue()) {
            renderXpBar(centerX, matrices);
        }
    }

    private void renderHotbarBackground(MatrixStack matrices, int centerX, int screenHeight, PlayerEntity player) {
        float roundValue = round.getValueFloat();
        Color bgColor = backgroundColor.getValue();

        if (player.getOffHandStack().isEmpty()) {
            Render2DUtil.drawRoundedRect(matrices, centerX - 90, screenHeight - 25, 180, 20, roundValue, bgColor);
        } else if (leftHandMode.getValue() == LeftHandMode.Merged) {
            Render2DUtil.drawRoundedRect(matrices, centerX - 111, screenHeight - 25, 201, 20, roundValue, bgColor);
            Render2DUtil.verticalGradient(matrices, centerX - 109 + 18, screenHeight - 22, centerX - 108 + 18 - 0.5f, screenHeight - 11, 
                injectAlpha(selectedColor.getValue(), 0), selectedColor.getValue());
            Render2DUtil.verticalGradient(matrices, centerX - 109 + 18, screenHeight - 11, centerX - 108 + 18 - 0.5f, screenHeight - 5, 
                selectedColor.getValue(), injectAlpha(selectedColor.getValue(), 0));
        } else {
            Render2DUtil.drawRoundedRect(matrices, centerX - 90, screenHeight - 25, 180, 20, roundValue, bgColor);
            Render2DUtil.drawRoundedRect(matrices, centerX - 112.5f, screenHeight - 25, 20, 20, roundValue, bgColor);
        }

        Color selectColor = selectedColor.getValue();
        Render2DUtil.drawRoundedRect(matrices, centerX - 88 + player.getInventory().selectedSlot * 19.8f, screenHeight - 24, 17, 17, roundValue, selectColor);
    }

    public static void renderHotbarItems(DrawContext context, int centerX, int screenHeight, PlayerEntity player) {
        int itemY = screenHeight - 16 - 3;

        if (!player.getOffHandStack().isEmpty()) {
            if (Hotbar.INSTANCE != null && Hotbar.INSTANCE.leftHandMode.getValue() == LeftHandMode.Merged) {
                renderHotbarItem(context, centerX - 109, itemY - 5, player.getOffHandStack());
            } else {
                renderHotbarItem(context, centerX - 111, itemY - 5, player.getOffHandStack());
            }
        }

        for (int i = 0; i < 9; ++i) {
            int itemX = centerX - 90 + i * 20 + 2;
            ItemStack itemStack = player.getInventory().main.get(i);
            if (i == player.getInventory().selectedSlot) {
                renderHotbarItem(context, itemX, itemY - 7, itemStack);
            } else {
                renderHotbarItem(context, itemX, itemY - 5, itemStack);
            }
        }
    }

    private static void renderHotbarItem(DrawContext context, int x, int y, ItemStack itemStack) {
        if (!itemStack.isEmpty()) {
            context.getMatrices().push();
            context.getMatrices().translate(x + 8, y + 12, 0.0F);
            context.getMatrices().scale(0.9f, 0.9f, 1.0F);
            context.getMatrices().translate(-(x + 8), -(y + 12), 0.0F);
            context.drawItem(itemStack, x, y);
            context.drawItemInSlot(mc.textRenderer, itemStack, x, y);
            context.getMatrices().pop();
        }
    }

    private void renderXpBar(int centerX, MatrixStack matrices) {
        if (mc.player.experienceLevel > 0) {
            String levelText = String.valueOf(mc.player.experienceLevel);
            int textWidth = (int) FontManager.ui.getWidth(levelText);
            int textX = (mc.getWindow().getScaledWidth() - textWidth) / 2;
            int textY = mc.getWindow().getScaledHeight() - 31 - 4;
            FontManager.ui.drawString(matrices, levelText, textX, textY, 8453920);
        }
    }

    private static Color injectAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }
}
