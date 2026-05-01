package dev.aicoder.mod.modules.impl.render;

import dev.aicoder.api.utils.render.Render2DUtil;
import dev.aicoder.core.impl.FontManager;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.ColorSetting;
import dev.aicoder.mod.modules.settings.impl.EnumSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.DrawContext;

import java.awt.Color;

public class WaterMark extends Module {
    public static WaterMark INSTANCE;
    public final EnumSetting<Mode> mode = this.add(new EnumSetting<>("Mode", Mode.Big));
    public final SliderSetting x = this.add(new SliderSetting("X", 5.0, 0.0, 1000.0, 1.0));
    public final SliderSetting y = this.add(new SliderSetting("Y", 5.0, 0.0, 1000.0, 1.0));
    public final ColorSetting textColor = this.add(new ColorSetting("TextColor", new Color(-1)));
    public final ColorSetting backgroundColor = this.add(new ColorSetting("BackgroundColor", new Color(0x7C2F2F2F, true)));

    public enum Mode {
        Big, Small, Classic
    }

    public WaterMark() {
        super("WaterMark", Module.Category.Render);
        this.setChinese("水印");
        INSTANCE = this;
    }

    @Override
    public void onRender2D(DrawContext context, float tickDelta) {
        if (nullCheck()) {
            return;
        }

        switch (mode.getValue()) {
            case Big:
                renderBig(context);
                break;
            case Small:
                renderSmall(context);
                break;
            case Classic:
                renderClassic(context);
                break;
        }
    }

    private void renderBig(DrawContext context) {
        float posX = x.getValueFloat();
        float posY = y.getValueFloat();
        Color bgColor = backgroundColor.getValue();
        
        Render2DUtil.drawRoundedRect(context.getMatrices(), posX, posY, 106, 30, 3.0f, bgColor);
        FontManager.ui.drawString(context.getMatrices(), "Endorphins", posX + 5.5f, posY + 5.0f, textColor.getValue().getRGB());
        FontManager.small.drawString(context.getMatrices(), "V4", posX + 35.5f, posY + 21.0f, textColor.getValue().getRGB());
    }

    private void renderSmall(DrawContext context) {
        float posX = x.getValueFloat();
        float posY = y.getValueFloat();
        String username = mc.getSession().getUsername();
        String serverInfo = mc.isInSingleplayer() ? "SinglePlayer" : (mc.getNetworkHandler() != null ? mc.getNetworkHandler().getServerInfo().address : "Unknown");
        String info = "| " + username + " | " + serverInfo;
        String fullText = "Endorphins " + info;
        
        float width = FontManager.ui.getWidth(fullText) + 8;
        Color bgColor = backgroundColor.getValue();
        
        Render2DUtil.drawRoundedRect(context.getMatrices(), posX, posY, width, 14, 3.0f, bgColor);
        FontManager.ui.drawString(context.getMatrices(), "Endorphins ", posX + 4.0f, posY + 4.0f, textColor.getValue().getRGB());
        FontManager.ui.drawString(context.getMatrices(), info, posX + 4.0f + FontManager.ui.getWidth("Endorphins "), posY + 4.0f, textColor.getValue().getRGB());
    }

    private void renderClassic(DrawContext context) {
        float posX = x.getValueFloat();
        float posY = y.getValueFloat();
        
        FontManager.ui.drawString(context.getMatrices(), "Endorphins V4", posX, posY, textColor.getValue().getRGB());
    }
}
