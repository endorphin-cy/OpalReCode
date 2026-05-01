package dev.aicoder.mod.modules.impl.client.island;

import dev.aicoder.Endorphins;
import dev.aicoder.Vitality;
import dev.aicoder.api.utils.player.InventoryUtil;
import dev.aicoder.api.utils.skia.Skia;
import dev.aicoder.api.utils.skia.font.FontHelper;
import dev.aicoder.api.utils.skia.font.Fonts;
import dev.aicoder.core.impl.shaders.RenderShaderUtil;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.impl.client.DynamicIsland;
import io.github.humbleui.skija.Font;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class IslandManager {
    private static final MinecraftClient MC = MinecraftClient.getInstance();
    private static final String DEFAULT_LOGO = "assets/endorphins/textures/island/endorphins-logo.png";
    private static final String DEFAULT_BOLD_FONT = "C:\\Windows\\Fonts\\arialbd.ttf";
    private static final float TITLE_FONT_SIZE = 20.0f;
    private static final float BODY_FONT_SIZE = 17.0f;
    private static final float COMPACT_TITLE_FONT_SIZE = 5.1f;
    private static final float COMPACT_BODY_FONT_SIZE = 4.5f;
    private static final float DEFAULT_RADIUS = 8.0f;
    private static final float DEFAULT_LOGO_SIZE = 13.0f;
    private static final float DEFAULT_LOGO_GAP = 4.8f;
    private static final float DEFAULT_BRAND_SIZE = 6.4f;
    private static final float DEFAULT_MAIN_SIZE = 6.1f;
    private static final float DEFAULT_SUB_SIZE = 5.3f;
    private static final float DEFAULT_HORIZONTAL_PADDING = 8.0f;
    private static final float DEFAULT_VERTICAL_PADDING = 5.5f;
    private static final float DEFAULT_DIVIDER_WIDTH = 0.75f;
    private static final float DEFAULT_DIVIDER_HEIGHT = 12.0f;
    private static final float DEFAULT_SECTION_SPACING = 9.0f;
    private static final float TOP_MARGIN = 24.0f;
    public static final float SHELL_MIN_WIDTH = 188.0f;
    public static final float SHELL_MIN_HEIGHT = 24.0f;
    public static final float CONTENT_PADDING_X = 6.0f;
    public static final float CONTENT_PADDING_Y = 4.0f;
    public static final float CONTENT_ROW_HEIGHT = 11.0f;
    public static final float ICON_SIZE = 10.0f;
    public static final float TEXT_OFFSET_X = 19.0f;
    public static final float TITLE_OFFSET_Y = 4.5f;
    public static final float SUBTITLE_OFFSET_Y = 9.9f;
    public static final float PROGRESS_OFFSET_Y = 14.0f;
    public static final float PROGRESS_HEIGHT = 2.8f;

    private final List<IslandContent> contents = new ArrayList<>();
    private final ModuleToggleContent moduleToggleContent = new ModuleToggleContent();
    private final MusicAnimationContent musicAnimationContent = new MusicAnimationContent();
    private final MusicContent musicContent = new MusicContent();

    private float animWidth = SHELL_MIN_WIDTH;
    private float animHeight = SHELL_MIN_HEIGHT;
    private float animX;
    private float animY;
    private boolean positionInitialized;
    private IslandContent activeContent;

    public IslandManager() {
        addContent(musicAnimationContent);
        addContent(musicContent);
    }

    public void addContent(IslandContent content) {
        contents.add(content);
    }

    public ModuleToggleContent getModuleToggleContent() {
        return moduleToggleContent;
    }

    public MusicAnimationContent getMusicAnimationContent() {
        return musicAnimationContent;
    }

    public boolean onKeyPressed(int key) {
        return false;
    }

    public boolean updateLayout() {
        IslandContent active = contents.stream()
                .filter(IslandContent::shouldDisplay)
                .max(Comparator.comparingInt(IslandContent::getPriority))
                .orElse(null);
        activeContent = active;

        float targetWidth = active != null ? active.getWidth() : getDefaultWidth();
        float targetHeight = active != null ? active.getHeight() : getDefaultHeight();
        animWidth = approach(animWidth, targetWidth, 0.18f);
        animHeight = approach(animHeight, targetHeight, 0.18f);

        float x = (MC.getWindow().getScaledWidth() - animWidth) * 0.5f + getXOffset();
        float y = TOP_MARGIN + getYOffset();
        if (!positionInitialized) {
            animX = x;
            animY = y;
            positionInitialized = true;
        } else {
            animX = approach(animX, x, 0.22f);
            animY = approach(animY, y, 0.22f);
        }
        return true;
    }

    public void renderShell(DrawContext context) {
        Skia.save();
        try {
            renderShellInternal(context);
        } finally {
            Skia.restore();
        }
    }

    public void renderContent() {
        Skia.save();
        Skia.clip(animX, animY, animWidth, animHeight, DEFAULT_RADIUS);
        if (activeContent != null) {
            activeContent.render(animX, animY);
        } else {
            renderDefault();
        }
        Skia.restore();
    }

    public void renderModuleNotifications() {
        moduleToggleContent.renderOverlay(MC.getWindow().getScaledWidth(), MC.getWindow().getScaledHeight());
    }

    private void renderShellInternal(DrawContext context) {
        Color theme = getThemeColor();
        Color glassBase = new Color(255, 255, 255, 58);
        int framebufferTexture = RenderShaderUtil.captureMainFramebufferTexture();

        RenderShaderUtil.drawRoundedPanelShader(
                context.getMatrices(),
                animX,
                animY,
                animWidth,
                animHeight,
                DEFAULT_RADIUS,
                0.0f,
                1.0f,
                8.0f,
                framebufferTexture,
                glassBase,
                withAlpha(theme, 0)
        );
    }

    private void renderDefault() {
        Font brandFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_BRAND_SIZE);
        Font mainFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_MAIN_SIZE);
        Font subFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_SUB_SIZE);

        String brand = "Endorphins";
        String releaseTitle = "Release";
        String version = "v" + Vitality.VERSION;
        String fps = limitDefaultLine(getCurrentFpsValue(), 44.0f, mainFont);
        String server = limitDefaultLine(getCurrentServerIP(), 52.0f, subFont);

        float brandBlockWidth = DEFAULT_LOGO_SIZE + DEFAULT_LOGO_GAP + Skia.getStringWidth(brand, brandFont);
        float releaseTitleWidth = Skia.getStringWidth(releaseTitle, mainFont);
        float versionWidth = Skia.getStringWidth(version, subFont);
        float releaseBlockWidth = Math.max(releaseTitleWidth, versionWidth);
        float pingWidth = Skia.getStringWidth(fps, mainFont);
        float serverWidth = Skia.getStringWidth(server, subFont);
        float pingBlockWidth = Math.max(pingWidth, serverWidth);
        float left = animX;
        float right = animX + animWidth;
        float spacing = DEFAULT_SECTION_SPACING;
        float dividerX1 = left + spacing + brandBlockWidth + spacing;
        float dividerX2 = dividerX1 + DEFAULT_DIVIDER_WIDTH + spacing + releaseBlockWidth + spacing;
        float firstCenterX = (left + dividerX1 - DEFAULT_DIVIDER_WIDTH * 0.5f) * 0.5f;
        float secondLeft = dividerX1 + DEFAULT_DIVIDER_WIDTH * 0.5f;
        float secondRight = dividerX2 - DEFAULT_DIVIDER_WIDTH * 0.5f;
        float secondCenterX = (secondLeft + secondRight) * 0.5f;
        float thirdLeft = dividerX2 + DEFAULT_DIVIDER_WIDTH * 0.5f;
        float thirdCenterX = (thirdLeft + right) * 0.5f;
        float centerY = animY + animHeight * 0.5f;
        float titleY = centerY - 6.3f;
        float subY = centerY + 2.3f;
        float brandStartX = firstCenterX - brandBlockWidth * 0.5f;
        float logoY = animY + (animHeight - DEFAULT_LOGO_SIZE) * 0.5f;

        Skia.drawResourceImageContained(DEFAULT_LOGO, brandStartX, logoY, DEFAULT_LOGO_SIZE, DEFAULT_LOGO_SIZE);
        float brandX = brandStartX + DEFAULT_LOGO_SIZE + DEFAULT_LOGO_GAP;
        Skia.drawText(brand, brandX, centerY - 2.1f, Color.WHITE, brandFont);

        float dividerY = animY + (animHeight - DEFAULT_DIVIDER_HEIGHT) * 0.5f;
        Skia.drawRect(dividerX1 - DEFAULT_DIVIDER_WIDTH * 0.5f, dividerY, DEFAULT_DIVIDER_WIDTH, DEFAULT_DIVIDER_HEIGHT, new Color(255, 255, 255, 92));
        Skia.drawRect(dividerX2 - DEFAULT_DIVIDER_WIDTH * 0.5f, dividerY, DEFAULT_DIVIDER_WIDTH, DEFAULT_DIVIDER_HEIGHT, new Color(255, 255, 255, 92));

        float releaseTitleX = secondCenterX - releaseTitleWidth * 0.5f;
        float versionX = secondCenterX - versionWidth * 0.5f;
        Skia.drawText(releaseTitle, releaseTitleX, titleY, Color.WHITE, mainFont);
        Skia.drawText(version, versionX, subY, Color.WHITE, subFont);

        float pingX = thirdCenterX - pingWidth * 0.5f;
        float serverX = thirdCenterX - serverWidth * 0.5f;
        Skia.drawText(fps, pingX, titleY, Color.WHITE, mainFont);
        Skia.drawText(server, serverX, subY, Color.WHITE, subFont);
    }

    private float getDefaultWidth() {
        Font brandFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_BRAND_SIZE);
        Font mainFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_MAIN_SIZE);
        Font subFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_SUB_SIZE);
        String brand = "Endorphins";
        String releaseTitle = "Release";
        String version = "v" + Vitality.VERSION;
        String fps = limitDefaultLine(getCurrentFpsValue(), 44.0f, mainFont);
        String server = limitDefaultLine(getCurrentServerIP(), 52.0f, subFont);
        float brandBlockWidth = DEFAULT_LOGO_SIZE + DEFAULT_LOGO_GAP + Skia.getStringWidth(brand, brandFont);
        float releaseBlockWidth = Math.max(Skia.getStringWidth(releaseTitle, mainFont), Skia.getStringWidth(version, subFont));
        float pingBlockWidth = Math.max(Skia.getStringWidth(fps, mainFont), Skia.getStringWidth(server, subFont));
        return brandBlockWidth
                + releaseBlockWidth
                + pingBlockWidth
                + DEFAULT_DIVIDER_WIDTH * 2.0f
                + DEFAULT_SECTION_SPACING * 6.0f;
    }

    private float getDefaultHeight() {
        Font mainFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_MAIN_SIZE);
        Font subFont = FontHelper.loadSystem(DEFAULT_BOLD_FONT, DEFAULT_SUB_SIZE);
        float infoHeight = Skia.getFontHeight(mainFont) + Skia.getFontHeight(subFont) + 2.6f;
        return Math.max(SHELL_MIN_HEIGHT, Math.max(DEFAULT_LOGO_SIZE, infoHeight) + DEFAULT_VERTICAL_PADDING * 2.0f);
    }

    public static Color getThemeColor() {
        DynamicIsland island = DynamicIsland.INSTANCE;
        return island != null ? island.themeColor.getValue() : new Color(100, 150, 255, 255);
    }

    public static Color getButtonColor() {
        DynamicIsland island = DynamicIsland.INSTANCE;
        return island != null ? island.buttonColor.getValue() : new Color(255, 255, 255, 92);
    }

    public static float getXOffset() {
        DynamicIsland island = DynamicIsland.INSTANCE;
        return island != null ? island.xOffset.getValueFloat() : 0.0f;
    }

    public static float getYOffset() {
        DynamicIsland island = DynamicIsland.INSTANCE;
        return island != null ? island.yOffset.getValueFloat() : 0.0f;
    }

    public static float approach(float current, float target, float factor) {
        return current + (target - current) * Math.max(0.01f, Math.min(1.0f, factor));
    }

    public static float textWidth(String text) {
        return Skia.getStringWidth(text, Fonts.getMiSans(BODY_FONT_SIZE));
    }

    public static float textHeight() {
        return Skia.getFontHeight(Fonts.getMiSans(BODY_FONT_SIZE));
    }

    public static void drawText(String text, float x, float y, Color color, boolean bold) {
        Skia.drawText(text, x, y, color, Skia.getDefaultFont(bold ? TITLE_FONT_SIZE : BODY_FONT_SIZE, bold));
    }

    public static void drawDefaultText(String text, float x, float y, Color color) {
        Skia.drawText(text, x, y, color, Fonts.getProductSansMedium(DEFAULT_SUB_SIZE));
    }

    public static void drawCompactTitle(String text, float x, float y, Color color) {
        Skia.drawText(text, x, y, color, Fonts.getProductSansMedium(COMPACT_TITLE_FONT_SIZE));
    }

    public static void drawCompactBody(String text, float x, float y, Color color) {
        Skia.drawText(text, x, y, color, FontHelper.loadSystem(DEFAULT_BOLD_FONT, COMPACT_BODY_FONT_SIZE));
    }

    public static float compactTitleWidth(String text) {
        return Skia.getStringWidth(text, Fonts.getProductSansMedium(COMPACT_TITLE_FONT_SIZE));
    }

    public static float compactBodyWidth(String text) {
        return Skia.getStringWidth(text, Fonts.getProductSansMedium(COMPACT_BODY_FONT_SIZE));
    }

    public static void drawUserIcon(float x, float y, float size, Color color) {
        float headRadius = size * 0.22f;
        float headCenterX = x + size * 0.5f;
        float headCenterY = y + size * 0.26f;
        Skia.drawCircle(headCenterX, headCenterY, headRadius, color);
        float bodyX = x + size * 0.12f;
        float bodyY = y + size * 0.50f;
        float bodyWidth = size * 0.76f;
        float bodyHeight = size * 0.38f;
        Skia.drawRoundedRect(bodyX, bodyY, bodyWidth, bodyHeight, bodyHeight * 0.48f, color);
    }

    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static void drawProgressBar(float x, float y, float width, float height, float progress, Color fill) {
        Skia.drawRoundedRect(x, y, width, height, height * 0.5f, new Color(255, 255, 255, 62));
        float clamped = Math.max(0.0f, Math.min(1.0f, progress));
        if (clamped > 0.0f) {
            Skia.drawRoundedRect(x, y, width * clamped, height, height * 0.5f, fill);
        }
    }

    public static void drawModuleIcon(float x, float y, float size, Color color) {
        float radius = Math.min(10.0f, size * 0.34f);
        Skia.drawRoundedRect(x, y, size, size, radius, getButtonColor());
        float pad = size * 0.23f;
        float inner = size - pad * 2.0f;
        Skia.drawRoundedRect(x + pad, y + pad, inner, inner, Math.max(5.0f, radius - 3.0f), withAlpha(color, 220));
        Skia.drawRoundedRectOutline(x, y, size, size, radius, 1.35f, withAlpha(Color.WHITE, 78));
    }

    public static void drawCheckIcon(float x, float y, float size, Color color) {
        float radius = Math.min(6.0f, size * 0.34f);
        Skia.drawRoundedRect(x, y, size, size, radius, getButtonColor());
        float pad = size * 0.28f;
        float lineWidth = Math.max(1.1f, size * 0.085f);
        Skia.drawLine(x + pad, y + size * 0.55f, x + size * 0.45f, y + size * 0.73f, lineWidth, color);
        Skia.drawLine(x + size * 0.45f, y + size * 0.73f, x + size - pad, y + pad, lineWidth, color);
    }

    public static void drawCrossIcon(float x, float y, float size, Color color) {
        float radius = Math.min(6.0f, size * 0.34f);
        Skia.drawRoundedRect(x, y, size, size, radius, getButtonColor());
        float pad = size * 0.28f;
        float lineWidth = Math.max(1.1f, size * 0.085f);
        Skia.drawLine(x + pad, y + pad, x + size - pad, y + size - pad, lineWidth, color);
        Skia.drawLine(x + size - pad, y + pad, x + pad, y + size - pad, lineWidth, color);
    }

    private static String limitDefaultLine(String text, float width, Font font) {
        return Skia.getLimitText(text, font, width);
    }

    public static String getUsername() {
        return MC.getSession() != null ? MC.getSession().getUsername() : "Player";
    }

    public static String getCurrentServerIP() {
        ServerInfo serverInfo = MC.getCurrentServerEntry();
        String value = serverInfo != null ? serverInfo.address : "single";
        return value.length() > 14 ? value.substring(0, 11) + "..." : value;
    }

    public static String getCurrentFpsValue() {
        return Endorphins.FPS != null ? Endorphins.FPS.getFps() + " fps" : "0 fps";
    }

    public static int getBlockCount() {
        if (MC.player == null) {
            return 0;
        }
        int total = 0;
        for (ItemStack stack : InventoryUtil.getInventoryAndHotbarSlots().values()) {
            if (stack.getItem() instanceof BlockItem) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static String keyName(int key) {
        String name = GLFW.glfwGetKeyName(key, 0);
        if (name != null && !name.isBlank()) {
            return name.toUpperCase();
        }
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_BACKSPACE -> "BACKSPACE";
            default -> "KEY_" + key;
        };
    }

    public static boolean isMovementModuleEnabled(String name) {
        Module module = Endorphins.MODULE != null ? Endorphins.MODULE.getModuleByName(name) : null;
        return module != null && module.isOn();
    }
}
