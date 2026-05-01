package wtf.opal.client.feature.module.impl.visual.overlay.impl.targetinfo;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import wtf.opal.client.OpalClient;
import wtf.opal.client.feature.helper.impl.LocalDataWatch;
import wtf.opal.client.feature.helper.impl.player.TotemPopTracker;
import wtf.opal.client.feature.helper.impl.server.impl.HypixelServer;
import wtf.opal.client.feature.module.impl.combat.killaura.KillAuraModule;
import wtf.opal.client.feature.module.impl.combat.killaura.target.CurrentTarget;
import wtf.opal.client.feature.module.impl.visual.overlay.IOverlayElement;
import wtf.opal.client.feature.module.impl.visual.overlay.OverlayModule;
import wtf.opal.client.feature.module.property.impl.ScreenPositionProperty;
import wtf.opal.client.renderer.NVGRenderer;
import wtf.opal.client.renderer.repository.FontRepository;
import wtf.opal.client.renderer.text.NVGTextRenderer;
import wtf.opal.utility.render.ColorUtility;
import wtf.opal.utility.render.ESPUtility;
import wtf.opal.utility.render.OrderedTextVisitor;
import wtf.opal.utility.render.animation.Animation;
import wtf.opal.utility.render.animation.Easing;

import java.text.DecimalFormat;
import static wtf.opal.client.Constants.mc;

public final class TargetInfoElement implements IOverlayElement {

    private static final NVGTextRenderer BOLD_FONT = FontRepository.getFont("productsans-bold");
    private static final NVGTextRenderer MEDIUM_FONT = FontRepository.getFont("productsans-medium");
    private static final NVGTextRenderer CJK_FONT = FontRepository.getChineseFont();
    private static final NVGTextRenderer JP_FONT = FontRepository.getJapaneseFont();
    private static final NVGTextRenderer KR_FONT = FontRepository.getKoreanFont();
    private static final DecimalFormat HEALTH_DF = new DecimalFormat("0.#");

    private final Animation targetAnimation, healthAnimation;
    private final TargetInfoSettings settings;
    private Target currentTarget, lastTarget;

    public TargetInfoElement(final OverlayModule module) {
        this.settings = new TargetInfoSettings(module);

        this.targetAnimation = new Animation(Easing.EASE_OUT_EXPO, 200);
        this.targetAnimation.setValue(1);

        this.healthAnimation = new Animation(Easing.EASE_OUT_EXPO, 1000);
    }

    public void initialize() {
    }

    @Override
    public void render(DrawContext context, float delta, boolean isBloom) {
        final Target target = this.getTarget();
        if (target == null) {
            return;
        }

        // EnemyInfo-like card layout (ported conceptually; NanoVG implementation).
        final float scale = this.settings.getScale();
        final float xOffset = this.settings.getXOffset();
        final float yOffset = this.settings.getYOffset();

        final float NAME_FONT_SIZE = 10.5F;
        final float HP_FONT_SIZE = 7.5F;

        final float PADDING = 6.0F;
        final float LINE_GAP = 1.0F;
        final float HEALTH_BAR_GAP = 1.0F;
        final float HEALTH_BAR_HEIGHT = 4.0F;
        final float HEALTH_BAR_RADIUS = 2.0F;
        final float CARD_RADIUS = 7.0F;
        final float BAR_WIDTH = 72.0F;

        final boolean showDistance = this.settings.isShowDistance();
        final boolean showTotems = this.settings.isShowTotems();
        final boolean showHealthBar = this.settings.isShowHealthBar();

        final String baseName = target.getFormattedName();
        final String nameLine = showDistance && mc.player != null
                ? baseName + " [" + HEALTH_DF.format(mc.player.distanceTo(target.entity)) + "m]"
                : baseName;

        final float healthNow = target.entity.getHealth() + target.entity.getAbsorptionAmount();
        final String hpLine = HEALTH_DF.format(healthNow) + " HP";

        final String totemLine = (showTotems && target.entity instanceof net.minecraft.entity.player.PlayerEntity p)
                ? ("Pop: " + (TotemPopTracker.get() != null ? TotemPopTracker.get().getPops(p) : 0))
                : "";

        final ScreenPositionProperty screenPosition = this.settings.getScreenPosition();

        final NVGTextRenderer nameFont = pickFontForText(nameLine, BOLD_FONT);
        final float nameW = nameFont.getStringWidth(nameLine, NAME_FONT_SIZE);
        final float hpW = MEDIUM_FONT.getStringWidth(hpLine, HP_FONT_SIZE);
        final float totemW = showTotems ? MEDIUM_FONT.getStringWidth(totemLine, HP_FONT_SIZE) : 0.0F;

        float textW = Math.max(nameW, hpW);
        if (showTotems) textW = Math.max(textW, totemW);
        if (showHealthBar) textW = Math.max(textW, BAR_WIDTH);

        final float width = (PADDING * 2) + textW;

        final float nameH = nameFont.getStringHeight("Ag", NAME_FONT_SIZE);
        final float hpH = MEDIUM_FONT.getStringHeight("Ag", HP_FONT_SIZE);
        final float textBlockH =
                nameH
                        + LINE_GAP + (showTotems ? hpH : 0.0F)
                        + LINE_GAP + hpH
                        + (showHealthBar ? (HEALTH_BAR_GAP + HEALTH_BAR_HEIGHT) : 0.0F);

        final float height = (PADDING * 2) + textBlockH;

        final float[] followPos = this.settings.isFollowTarget()
                ? computeFollowPosition(target.entity, width * scale, height * scale, delta)
                : null;

        float x;
        float y;
        if (followPos != null) {
            x = followPos[0] + xOffset;
            y = followPos[1] + yOffset;
        } else {
            x = screenPosition.getScaledX() + xOffset;
            y = screenPosition.getScaledY() + yOffset;
        }

        screenPosition.setWidth(width * scale);
        screenPosition.setHeight(height * scale);

        // Keep within screen bounds (scaled coords).
        final float maxX = mc.getWindow().getScaledWidth() - (width * scale);
        final float maxY = mc.getWindow().getScaledHeight() - (height * scale);
        x = MathHelper.clamp(x, 0, Math.max(0, maxX));
        y = MathHelper.clamp(y, 0, Math.max(0, maxY));

        final float fx = x;
        final float fy = y;

        final float targetAnimationProgress = this.targetAnimation.getValue();
        final float healthAnimationProgress = this.healthAnimation.getValue();

        final float trueHealthPercent = MathHelper.clamp(
                (target.entity.getHealth() + target.entity.getAbsorptionAmount()) / (target.entity.getMaxHealth() + target.entity.getAbsorptionAmount()),
                0, 1
        );

        this.healthAnimation.run(trueHealthPercent);


        NVGRenderer.scale(scale, fx, fy, 0, 0, () -> {
            NVGRenderer.globalAlpha(targetAnimationProgress);

            // background (EnemyInfo style)
            NVGRenderer.roundedRect(fx, fy, width, height, CARD_RADIUS, 0xE808080A);
            NVGRenderer.roundedRectOutline(fx, fy, width, height, CARD_RADIUS, 1.0F, ColorUtility.applyOpacity(0xFFFFFFFF, 0.08F));

            // text block (centered vertically)
            final float textX = fx + PADDING;
            final float textTop = fy + (height - textBlockH) * 0.5F;

            float cursorY = textTop + nameH;
            nameFont.drawString(nameLine, textX, cursorY, NAME_FONT_SIZE, ColorUtility.getHudTextColor(1.0F));

            cursorY += LINE_GAP + hpH;
            if (showTotems) {
                MEDIUM_FONT.drawString(totemLine, textX, cursorY, HP_FONT_SIZE, ColorUtility.getHudMutedTextColor(0.95F));
                cursorY += LINE_GAP + hpH;
            }

            MEDIUM_FONT.drawString(hpLine, textX, cursorY, HP_FONT_SIZE, ColorUtility.getHudMutedTextColor(0.95F));

            if (showHealthBar) {
                final float barY = cursorY + HEALTH_BAR_GAP;
                final int barBg = 0xFF243446;
                final int barFill = 0xFF89D6FF;

                NVGRenderer.roundedRect(textX, barY, BAR_WIDTH, HEALTH_BAR_HEIGHT, HEALTH_BAR_RADIUS, barBg);

                final float fillW = Math.max(0.0F, Math.min(BAR_WIDTH, healthAnimationProgress * BAR_WIDTH));
                if (fillW > 0.5F) {
                    NVGRenderer.roundedRect(textX, barY, fillW, HEALTH_BAR_HEIGHT, HEALTH_BAR_RADIUS, barFill);
                }
            }
        });

        if (currentTarget != null) {
            lastTarget = currentTarget;
        }
    }

    /**
     * Anchor the card to the right side of the target's projected 2D bounds.
     * Returns null when the target is off-screen or projection fails.
     */
    private static float[] computeFollowPosition(final LivingEntity entity, final float scaledCardW, final float scaledCardH, final float tickDelta) {
        if (entity == null || mc.world == null || mc.getWindow() == null) {
            return null;
        }
        // Projection in scaled screen space.
        final var pos2d = ESPUtility.getEntityPositionsOn2D(entity, tickDelta);
        if (pos2d == null) return null;

        final float boxX = (float) pos2d.x;
        final float boxY = (float) pos2d.y;
        final float boxW = (float) pos2d.z;
        final float boxH = (float) pos2d.w;

        if (boxW <= 0.5f || boxH <= 0.5f) return null;

        final float gap = 6.0f;

        float x = boxX + boxW + gap;
        float y = boxY + (boxH * 0.5f) - (scaledCardH * 0.5f);

        // If we would go off the right edge, place card on the left.
        final float screenW = mc.getWindow().getScaledWidth();
        if (x + scaledCardW > screenW) {
            x = boxX - gap - scaledCardW;
        }

        return new float[]{x, y};
    }

    @Override
    public boolean isActive() {
        return this.settings.isEnabled();
    }

    private Target getTarget() {
        LivingEntity target = LocalDataWatch.get().lastEntityAttack.getRight();
        if (target != null && !LocalDataWatch.getTargetList().hasTarget(target.getId())) {
            target = null;
        }

        if (target == null) {
            final KillAuraModule killAuraModule = OpalClient.getInstance().getModuleRepository().getModule(KillAuraModule.class);
            if (killAuraModule.isEnabled()) {
                final CurrentTarget killAuraTarget = killAuraModule.getTargeting().getTarget();
                if (killAuraTarget != null) {
                    target = killAuraTarget.getEntity();
                }
            }
        }

        final Target preCurrentTarget = this.currentTarget;
        final Target preLastTarget = this.lastTarget;

        if (target != null) {
            if (this.currentTarget == null || this.currentTarget.entity.getId() != target.getId()) {
                this.currentTarget = new Target(target);
            }
        } else {
            if (mc.currentScreen instanceof ChatScreen) {
                if (this.currentTarget == null || this.currentTarget.entity.getId() != mc.player.getId()) {
                    this.currentTarget = new Target(mc.player);
                }
            } else {
                this.currentTarget = null;
            }
        }

        Target activeTarget = this.currentTarget;
        if (activeTarget == null) {
            if (this.targetAnimation.isFinished()) {
                this.lastTarget = null;
            } else {
                activeTarget = this.lastTarget;
                this.targetAnimation.run(0);
            }
        } else {
            this.targetAnimation.setValue(1);
            this.targetAnimation.reset();
        }

        if (activeTarget != null) {
            activeTarget.updateFormattedName();
        }

        return activeTarget;
    }

    private static NVGTextRenderer pickFontForText(final String text, final NVGTextRenderer fallback) {
        if (text == null || text.isEmpty()) return fallback;

        boolean hasCjk = false;
        boolean hasJp = false;
        boolean hasKr = false;

        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            // quick ASCII skip
            if (c <= 0x7F) continue;

            final int cp = c;
            // Hiragana / Katakana
            if ((cp >= 0x3040 && cp <= 0x30FF) || (cp >= 0x31F0 && cp <= 0x31FF)) {
                hasJp = true;
                break;
            }
            // Hangul
            if (cp >= 0xAC00 && cp <= 0xD7AF) {
                hasKr = true;
                break;
            }
            // CJK unified + ext A (good enough)
            if ((cp >= 0x4E00 && cp <= 0x9FFF) || (cp >= 0x3400 && cp <= 0x4DBF)) {
                hasCjk = true;
            }
        }

        if (hasJp) return JP_FONT;
        if (hasKr) return KR_FONT;
        if (hasCjk) return CJK_FONT;
        return fallback;
    }

    private static final class Target {

        private final LivingEntity entity;
        private String formattedName;

        private Target(final LivingEntity entity) {
            this.entity = entity;
        }

        private String getFormattedName() {
            if (this.formattedName != null) {
                return this.formattedName;
            }
            return this.entity.getName().getString();
        }

        private void updateFormattedName() {
            if (this.entity.getDisplayName() == null) {
                return;
            }

            if (this.formattedName != null
                    && LocalDataWatch.get().getKnownServerManager().getCurrentServer() instanceof HypixelServer
                    && this.entity.getDisplayName().getStyle().getColor() == TextColor.fromFormatting(Formatting.GRAY)) {
                return;
            }

            final OrderedTextVisitor visitor = new OrderedTextVisitor();
            this.entity.getDisplayName().asOrderedText().accept(visitor);
            this.formattedName = visitor.getFormattedString();
        }

    }

    @Override
    public boolean isBloom() {
        // This element draws its own opaque card. Rendering again in the bloom pass caused a "black avatar layer"
        // (card drawn without a skin texture). Keep it single-pass.
        return false;
    }
}
