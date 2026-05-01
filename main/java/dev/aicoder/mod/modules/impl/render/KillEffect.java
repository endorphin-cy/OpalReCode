package dev.aicoder.mod.modules.impl.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.aicoder.Endorphins;
import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.ClientTickEvent;
import dev.aicoder.api.events.impl.DeathEvent;
import dev.aicoder.api.utils.math.MathUtil;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.EnumSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KillEffect extends Module {
    private static final Identifier RING_TEXTURE = Identifier.of("endorphins", "textures/killeffect/yuanquan.png");
    private static final Identifier ARROW_TEXTURE = Identifier.of("endorphins", "textures/killeffect/jiantou.png");

    private final EnumSetting<KillEffectMode> mode = this.add(new EnumSetting<>("Mode", KillEffectMode.DEFAULT));
    private final BooleanSetting lightning = this.add(new BooleanSetting("Lightning", true, () -> mode.getValue() == KillEffectMode.DEFAULT));
    private final BooleanSetting levelUp = this.add(new BooleanSetting("LevelUp", true, () -> mode.getValue() == KillEffectMode.DEFAULT).setParent());
    private final SliderSetting lMaxPitch = this.add(new SliderSetting("LMaxPitch", 1.0, 0.0, 2.0, 0.1, () -> mode.getValue() == KillEffectMode.DEFAULT && levelUp.isOpen()));
    private final SliderSetting lMinPitch = this.add(new SliderSetting("LMinPitch", 1.0, 0.0, 2.0, 0.1, () -> mode.getValue() == KillEffectMode.DEFAULT && levelUp.isOpen()));
    private final BooleanSetting trident = this.add(new BooleanSetting("Trident", false, () -> mode.getValue() == KillEffectMode.DEFAULT).setParent());
    private final SliderSetting tMaxPitch = this.add(new SliderSetting("TMaxPitch", 1.0, 0.0, 2.0, 0.1, () -> mode.getValue() == KillEffectMode.DEFAULT && trident.isOpen()));
    private final SliderSetting tMinPitch = this.add(new SliderSetting("TMinPitch", 1.0, 0.0, 2.0, 0.1, () -> mode.getValue() == KillEffectMode.DEFAULT && trident.isOpen()));
    private final SliderSetting factor = this.add(new SliderSetting("Factor", 1.0, 1.0, 10.0, 1.0, () -> mode.getValue() == KillEffectMode.DEFAULT));
    private final SliderSetting duration = this.add(new SliderSetting("Duration", 3.0, 1.0, 10.0, 0.1, () -> mode.getValue() == KillEffectMode.HereHasALowiqDie));
    private final SliderSetting scale = this.add(new SliderSetting("Scale", 1.0, 0.1, 3.0, 0.1, () -> mode.getValue() == KillEffectMode.HereHasALowiqDie));
    private final BooleanSetting flash = this.add(new BooleanSetting("Flash", true, () -> mode.getValue() == KillEffectMode.HereHasALowiqDie));
    private final List<DeathEffect> deathEffects = new ArrayList<>();

    public KillEffect() {
        super("KillEffect", Module.Category.Render);
        this.setChinese("击杀效果");
    }

    @EventListener
    public void onPlayerDeath(DeathEvent event) {
        if (nullCheck()) {
            return;
        }
        PlayerEntity player = event.getPlayer();
        if (player == null || player == mc.player || Endorphins.FRIEND.isFriend(player)) {
            return;
        }

        if (mode.getValue() == KillEffectMode.DEFAULT) {
            for (int i = 0; i < factor.getValueInt(); i++) {
                doEffect(player);
            }
            return;
        }

        boolean exists = false;
        for (DeathEffect effect : deathEffects) {
            if (Math.abs(effect.posX - player.getX()) < 0.5
                    && Math.abs(effect.posY - (player.getY() + 1.0)) < 0.5
                    && Math.abs(effect.posZ - player.getZ()) < 0.5) {
                exists = true;
                break;
            }
        }
        if (!exists) {
            deathEffects.add(new DeathEffect(player.getX(), player.getY() + 1.0, player.getZ(), System.currentTimeMillis()));
        }
    }

    @EventListener
    public void onTick(ClientTickEvent event) {
        if (mc.world == null || mode.getValue() != KillEffectMode.HereHasALowiqDie) {
            return;
        }
        long now = System.currentTimeMillis();
        deathEffects.removeIf(effect -> now - effect.timestamp > (long) (duration.getValue() * 1000.0));
    }

    @Override
    public void onDisable() {
        deathEffects.clear();
    }

    @Override
    public void onRender3D(MatrixStack matrixStack) {
        if (mc.world == null || mode.getValue() != KillEffectMode.HereHasALowiqDie) {
            return;
        }

        Iterator<DeathEffect> iterator = deathEffects.iterator();
        while (iterator.hasNext()) {
            DeathEffect effect = iterator.next();
            if (!flash.getValue() || (System.currentTimeMillis() / 200L) % 2L == 0L) {
                drawEffect(matrixStack, effect.posX, effect.posY, effect.posZ, 1.0f);
            }
        }
    }

    private void doEffect(PlayerEntity player) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        if (lightning.getValue()) {
            LightningEntity lightningEntity = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
            lightningEntity.updatePosition(x, y, z);
            lightningEntity.refreshPositionAfterTeleport(x, y, z);
            mc.world.addEntity(lightningEntity);
        }
        if (levelUp.getValue()) {
            mc.world.playSound(mc.player, x, y, z, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 100.0f, MathUtil.random(lMinPitch.getValueFloat(), lMaxPitch.getValueFloat()));
        }
        if (trident.getValue()) {
            mc.world.playSound(mc.player, x, y, z, SoundEvents.ITEM_TRIDENT_THUNDER, SoundCategory.MASTER, 999.0f, MathUtil.random(tMinPitch.getValueFloat(), tMaxPitch.getValueFloat()));
        }
    }

    private void drawEffect(MatrixStack matrixStack, double x, double y, double z, float alpha) {
        matrixStack.push();
        double cameraX = mc.gameRenderer.getCamera().getPos().x;
        double cameraY = mc.gameRenderer.getCamera().getPos().y;
        double cameraZ = mc.gameRenderer.getCamera().getPos().z;
        matrixStack.translate(x - cameraX, y - cameraY, z - cameraZ);
        matrixStack.multiply(mc.gameRenderer.getCamera().getRotation());

        float scaleValue = 0.0245f * scale.getValueFloat();
        matrixStack.scale(scaleValue, scaleValue, scaleValue);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);

        RenderSystem.setShaderTexture(0, RING_TEXTURE);
        drawTexture(matrixStack, -32.0f, -32.0f, 64.0f, 64.0f);

        RenderSystem.setShaderTexture(0, ARROW_TEXTURE);
        drawTexture(matrixStack, -5.0f, -5.0f, 64.0f, 64.0f);

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        matrixStack.pop();
    }

    private void drawTexture(MatrixStack matrices, float x, float y, float width, float height) {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferBuilder = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        bufferBuilder.vertex(matrix, x, y + height, 0.0f).texture(0.0f, 0.0f);
        bufferBuilder.vertex(matrix, x + width, y + height, 0.0f).texture(1.0f, 0.0f);
        bufferBuilder.vertex(matrix, x + width, y, 0.0f).texture(1.0f, 1.0f);
        bufferBuilder.vertex(matrix, x, y, 0.0f).texture(0.0f, 1.0f);
        BuiltBuffer builtBuffer = bufferBuilder.end();
        BufferRenderer.drawWithGlobalProgram(builtBuffer);
    }

    @Override
    public String getInfo() {
        return mode.getValue().name();
    }

    public enum KillEffectMode {
        DEFAULT,
        HereHasALowiqDie
    }

    private record DeathEffect(double posX, double posY, double posZ, long timestamp) {
    }
}
