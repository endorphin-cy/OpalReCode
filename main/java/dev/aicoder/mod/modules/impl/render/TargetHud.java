package dev.aicoder.mod.modules.impl.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.aicoder.Endorphins;
import dev.aicoder.api.utils.render.Render2DUtil;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.impl.combat.Aura;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class TargetHud extends Module {
    public static TargetHud INSTANCE;

    public final BooleanSetting skipFriends = this.add(new BooleanSetting("SkipFriends", true));
    public final SliderSetting posX = this.add(new SliderSetting("PosX", 100, 0, 2000));
    public final SliderSetting posY = this.add(new SliderSetting("PosY", 100, 0, 2000));
    public final SliderSetting maxDistance = this.add(new SliderSetting("MaxDistance", 20, 5, 100));

    private static final int PADDING_X = 15;
    private static final int PADDING_Y = 10;
    private static final int COLUMN_GAP = 10;
    private static final int CENTER_TO_ARMOR_GAP = 15;
    private static final int MAIN_HEIGHT = 70;
    private static final int AVATAR_SIZE = 50;
    private static final int ARMOR_ICON_SIZE = 30;
    private static final int ARMOR_SLOT_WIDTH = 40;
    private static final int ARMOR_SLOT_GAP = 10;
    private static final int DURABILITY_WIDTH = 5;
    private static final int DURABILITY_HEIGHT = 3;
    private static final int DURABILITY_GAP = 1;
    private static final int HEALTH_BAR_HEIGHT = 8;
    private static final int CARD_RADIUS = 5;
    private static final int TRANSITION_MS = 200;
    private static final int TRANSITION_OFFSET_Y = 10;

    private static final float NAME_SCALE = 1.0f;
    private static final float STAT_SCALE = 1.0f;
    private static final float ITEM_SCALE = ARMOR_ICON_SIZE / 16.0f;

    private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 173);
    private static final Color TEXT_COLOR = Color.WHITE;
    private static final Color DIM_TEXT_COLOR = new Color(211, 211, 211, 255);
    private static final Color ACCENT_COLOR = new Color(70, 119, 255, 255);
    private static final Color HEALTH_COLOR = new Color(252, 65, 48, 255);
    private static final Color ARMOR_SLOT_COLOR = new Color(0, 0, 0, 76);
    private static final Color AVATAR_BG = new Color(18, 18, 18, 255);

    private PlayerEntity activeTarget;
    private PlayerEntity renderTarget;
    private long animationStart;
    private boolean disappearing;
    private float displayedHealth = -1.0f;

    public TargetHud() {
        super("TargetHud", Module.Category.Render);
        this.setChinese("鏁屼汉淇℃伅");
        INSTANCE = this;
        this.drawn.setValue(true);
    }

    @Override
    public void onRender2D(DrawContext drawContext, float tickDelta) {
        if (nullCheck() || !isOn()) {
            return;
        }

        PlayerEntity nextTarget = findRenderTarget();
        updateTargetState(nextTarget);

        if (renderTarget == null) {
            return;
        }

        updateDisplayedHealth(renderTarget);

        float animation = getAnimationValue();
        if (animation <= 0.01f) {
            return;
        }

        drawWaterTargetHud(drawContext, renderTarget, animation);
    }

    private PlayerEntity findRenderTarget() {
        if (mc.player == null || mc.world == null) {
            return null;
        }

        Entity auraTarget = Aura.target;
        if (auraTarget instanceof PlayerEntity player && isValidTarget(player)) {
            return player;
        }

        double closestDistance = maxDistance.getValue();
        PlayerEntity closest = null;
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (!isValidTarget(player)) {
                continue;
            }

            double distance = mc.player.distanceTo(player);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = player;
            }
        }
        return closest;
    }

    private boolean isValidTarget(PlayerEntity player) {
        if (player == null || player == mc.player || !player.isAlive()) {
            return false;
        }
        if (skipFriends.getValue() && Endorphins.FRIEND.isFriend(player)) {
            return false;
        }
        return mc.player.distanceTo(player) <= maxDistance.getValue();
    }

    private void updateTargetState(PlayerEntity nextTarget) {
        long now = System.currentTimeMillis();

        if (nextTarget != null) {
            if (renderTarget == null || nextTarget != activeTarget || disappearing) {
                renderTarget = nextTarget;
                activeTarget = nextTarget;
                displayedHealth = nextTarget.getHealth() + nextTarget.getAbsorptionAmount();
                animationStart = now;
                disappearing = false;
            } else {
                activeTarget = nextTarget;
                renderTarget = nextTarget;
            }
            return;
        }

        activeTarget = null;
        if (renderTarget != null && !disappearing) {
            disappearing = true;
            animationStart = now;
        }

        if (disappearing && now - animationStart >= TRANSITION_MS) {
            renderTarget = null;
            disappearing = false;
        }
    }

    private void updateDisplayedHealth(PlayerEntity target) {
        float current = target.getHealth() + target.getAbsorptionAmount();
        if (displayedHealth < 0.0f) {
            displayedHealth = current;
            return;
        }

        float diff = current - displayedHealth;
        if (Math.abs(diff) < 0.05f) {
            displayedHealth = current;
        } else {
            displayedHealth += diff * 0.2f;
        }
    }

    private float getAnimationValue() {
        float progress = Math.min(1.0f, (System.currentTimeMillis() - animationStart) / (float) TRANSITION_MS);
        float eased = easeOutCubic(progress);
        return disappearing ? 1.0f - eased : eased;
    }

    private float easeOutCubic(float value) {
        float inverse = 1.0f - value;
        return 1.0f - inverse * inverse * inverse;
    }

    private void drawWaterTargetHud(DrawContext drawContext, PlayerEntity target, float animation) {
        TextRenderer textRenderer = mc.textRenderer;
        MatrixStack matrices = drawContext.getMatrices();

        List<ItemStack> armorItems = collectArmorItems(target);
        float centerWidth = Math.max(getNameWidth(textRenderer, target), getStatsWidth(textRenderer, target));
        float armorWidth = getArmorBlockWidth(armorItems.size());
        float cardWidth = PADDING_X * 2.0f + AVATAR_SIZE + COLUMN_GAP + centerWidth + (armorWidth > 0.0f ? CENTER_TO_ARMOR_GAP + armorWidth : 0.0f);
        float cardHeight = MAIN_HEIGHT + HEALTH_BAR_HEIGHT;

        float baseX = posX.getValueFloat();
        float baseY = posY.getValueFloat();
        float animatedY = baseY - (1.0f - animation) * TRANSITION_OFFSET_Y;
        int alpha = Math.max(0, Math.min(255, Math.round(255.0f * animation)));

        matrices.push();
        Render2DUtil.drawRoundedRect(matrices, baseX, animatedY, cardWidth, cardHeight, CARD_RADIUS, applyAlpha(BACKGROUND_COLOR, alpha));

        float avatarX = baseX + PADDING_X;
        float avatarY = animatedY + PADDING_Y;
        drawAvatar(drawContext, target, avatarX, avatarY, alpha);

        float centerX = avatarX + AVATAR_SIZE + COLUMN_GAP;
        drawName(drawContext, textRenderer, target, centerX, animatedY + 13.0f, alpha);
        drawStats(drawContext, textRenderer, target, centerX, animatedY + 37.0f, alpha);

        if (!armorItems.isEmpty()) {
            float armorX = centerX + centerWidth + CENTER_TO_ARMOR_GAP;
            float armorY = animatedY + PADDING_Y + (AVATAR_SIZE - ARMOR_ICON_SIZE) * 0.5f;
            drawArmorStats(drawContext, armorItems, armorX, armorY, animation, alpha);
        }

        drawHealthProgress(matrices, target, baseX, animatedY + MAIN_HEIGHT, cardWidth, alpha);
        matrices.pop();
    }

    private float getNameWidth(TextRenderer textRenderer, PlayerEntity target) {
        return textRenderer.getWidth(target.getName().getString()) * NAME_SCALE;
    }

    private float getStatsWidth(TextRenderer textRenderer, PlayerEntity target) {
        String health = String.valueOf((int) Math.floor(target.getHealth() + target.getAbsorptionAmount()));
        String armor = String.valueOf(target.getArmor());
        float healthWidth = Math.max(18.0f, textRenderer.getWidth(health) * STAT_SCALE) + 13.0f;
        float armorWidth = Math.max(18.0f, textRenderer.getWidth(armor) * STAT_SCALE) + 13.0f;
        return healthWidth + 10.0f + armorWidth;
    }

    private float getArmorBlockWidth(int count) {
        if (count <= 0) {
            return 0.0f;
        }
        return count * ARMOR_SLOT_WIDTH + (count - 1) * ARMOR_SLOT_GAP;
    }

    private List<ItemStack> collectArmorItems(PlayerEntity target) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 3; i >= 0; i--) {
            ItemStack stack = target.getInventory().armor.get(i);
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        return items;
    }

    private void drawName(DrawContext drawContext, TextRenderer textRenderer, PlayerEntity target, float x, float y, int alpha) {
        drawScaledText(drawContext, textRenderer, target.getName().getString(), x, y, NAME_SCALE, withAlpha(TEXT_COLOR, alpha));
    }

    private void drawStats(DrawContext drawContext, TextRenderer textRenderer, PlayerEntity target, float x, float y, int alpha) {
        String healthValue = String.valueOf((int) Math.floor(target.getHealth() + target.getAbsorptionAmount()));
        String armorValue = String.valueOf(target.getArmor());

        float firstWidth = Math.max(18.0f, textRenderer.getWidth(healthValue) * STAT_SCALE);
        float secondX = x + firstWidth + 13.0f + 10.0f;

        drawScaledText(drawContext, textRenderer, healthValue, x, y, STAT_SCALE, withAlpha(DIM_TEXT_COLOR, alpha));
        drawHeartIcon(drawContext.getMatrices(), x + firstWidth + 5.0f, y + 1.0f, 9.0f, applyAlpha(HEALTH_COLOR, alpha));

        drawScaledText(drawContext, textRenderer, armorValue, secondX, y, STAT_SCALE, withAlpha(DIM_TEXT_COLOR, alpha));
        float secondWidth = Math.max(18.0f, textRenderer.getWidth(armorValue) * STAT_SCALE);
        drawShieldIcon(drawContext.getMatrices(), secondX + secondWidth + 5.0f, y + 1.0f, 9.0f, applyAlpha(ACCENT_COLOR, alpha));
    }

    private void drawArmorStats(DrawContext drawContext, List<ItemStack> armorItems, float x, float y, float animation, int alpha) {
        float currentX = x;
        for (ItemStack stack : armorItems) {
            drawArmorStatus(drawContext, stack, currentX, y, animation, alpha);
            currentX += ARMOR_SLOT_WIDTH + ARMOR_SLOT_GAP;
        }
    }

    private void drawArmorStatus(DrawContext drawContext, ItemStack stack, float x, float y, float animation, int alpha) {
        MatrixStack matrices = drawContext.getMatrices();
        matrices.push();
        matrices.translate(x, y, 0.0f);
        matrices.scale(ITEM_SCALE, ITEM_SCALE, 1.0f);
        drawContext.drawItem(stack, 0, 0);
        matrices.pop();

        int overlayAlpha = Math.round((1.0f - animation) * 180.0f);
        if (overlayAlpha > 0) {
            Render2DUtil.drawRect(matrices, x, y, ARMOR_ICON_SIZE, ARMOR_ICON_SIZE, new Color(0, 0, 0, overlayAlpha));
        }

        int durability = getDurabilityLevel(stack);
        float barX = x + ARMOR_ICON_SIZE + 5.0f;
        float barY = y;
        for (int index = 10; index >= 1; index--) {
            boolean active = index <= durability;
            Color color = active ? applyAlpha(ACCENT_COLOR, alpha) : applyAlpha(ARMOR_SLOT_COLOR, alpha);
            Render2DUtil.drawRoundedRect(matrices, barX, barY, DURABILITY_WIDTH, DURABILITY_HEIGHT, 1.0f, color);
            barY += DURABILITY_HEIGHT + DURABILITY_GAP;
        }
    }

    private int getDurabilityLevel(ItemStack stack) {
        if (!stack.isDamageable() || stack.getMaxDamage() <= 0) {
            return 10;
        }
        float ratio = 1.0f - stack.getDamage() / (float) stack.getMaxDamage();
        return Math.max(0, Math.min(10, (int) Math.ceil(ratio * 10.0f)));
    }

    private void drawHealthProgress(MatrixStack matrices, PlayerEntity target, float x, float y, float width, int alpha) {
        float maxHealth = Math.max(1.0f, target.getMaxHealth() + target.getAbsorptionAmount());
        float progress = Math.max(0.0f, Math.min(1.0f, displayedHealth / maxHealth));
        float fillWidth = width * progress;
        if (fillWidth <= 0.0f) {
            return;
        }
        Render2DUtil.drawRoundedRect(matrices, x, y, fillWidth, HEALTH_BAR_HEIGHT, 2.0f, applyAlpha(HEALTH_COLOR, alpha));
    }

    private void drawAvatar(DrawContext drawContext, PlayerEntity target, float x, float y, int alpha) {
        PlayerListEntry entry = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(target.getUuid()) : null;
        if (entry == null) {
            Render2DUtil.drawRoundedRect(drawContext.getMatrices(), x, y, AVATAR_SIZE, AVATAR_SIZE, 5.0f, applyAlpha(AVATAR_BG, alpha));
            return;
        }

        Identifier skinTexture = entry.getSkinTextures().texture();
        Render2DUtil.drawRoundedRect(drawContext.getMatrices(), x, y, AVATAR_SIZE, AVATAR_SIZE, 5.0f, applyAlpha(AVATAR_BG, alpha));

        int inset = 1;
        int drawX = Math.round(x) + inset;
        int drawY = Math.round(y) + inset;
        int drawSize = AVATAR_SIZE - inset * 2;

        RenderSystem.enableBlend();
        drawContext.drawTexture(skinTexture, drawX, drawY, drawSize, drawSize, 8.0f, 8.0f, 8, 8, 64, 64);
        drawContext.drawTexture(skinTexture, drawX, drawY, drawSize, drawSize, 40.0f, 8.0f, 8, 8, 64, 64);
        RenderSystem.disableBlend();

        int overlayAlpha = Math.round((255 - alpha) * 0.85f);
        if (overlayAlpha > 0) {
            Render2DUtil.drawRect(drawContext.getMatrices(), drawX, drawY, drawSize, drawSize, new Color(0, 0, 0, overlayAlpha));
        }
    }

    private void drawScaledText(DrawContext drawContext, TextRenderer textRenderer, String text, float x, float y, float scale, int color) {
        MatrixStack matrices = drawContext.getMatrices();
        matrices.push();
        matrices.translate(x, y, 0.0f);
        matrices.scale(scale, scale, 1.0f);
        drawContext.drawText(textRenderer, Text.literal(text), 0, 0, color, false);
        matrices.pop();
    }

    private void drawHeartIcon(MatrixStack matrices, float x, float y, float size, Color color) {
        float radius = size * 0.23f;
        Render2DUtil.drawCircle(matrices, x + size * 0.33f, y + size * 0.30f, radius, color, 24);
        Render2DUtil.drawCircle(matrices, x + size * 0.67f, y + size * 0.30f, radius, color, 24);

        matrices.push();
        matrices.translate(x + size * 0.5f, y + size * 0.56f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
        Render2DUtil.drawRect(matrices, -size * 0.20f, -size * 0.20f, size * 0.40f, size * 0.40f, color);
        matrices.pop();
    }

    private void drawShieldIcon(MatrixStack matrices, float x, float y, float size, Color color) {
        Render2DUtil.drawRoundedRect(matrices, x + size * 0.18f, y, size * 0.64f, size * 0.36f, size * 0.12f, color);

        matrices.push();
        matrices.translate(x + size * 0.5f, y + size * 0.46f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
        Render2DUtil.drawRect(matrices, -size * 0.22f, -size * 0.22f, size * 0.44f, size * 0.44f, color);
        matrices.pop();
    }

    private int withAlpha(Color color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color.getRGB() & 0x00FFFFFF);
    }

    private Color applyAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(color.getAlpha(), alpha)));
    }
}
