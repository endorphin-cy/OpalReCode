/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.font.TextRenderer
 *  net.minecraft.client.gui.DrawContext
 *  net.minecraft.client.util.math.MatrixStack
 *  net.minecraft.entity.player.PlayerEntity
 *  net.minecraft.network.packet.Packet
 *  net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket
 *  net.minecraft.network.packet.s2c.play.GameMessageS2CPacket
 *  net.minecraft.sound.SoundCategory
 *  net.minecraft.sound.SoundEvents
 *  net.minecraft.util.hit.BlockHitResult
 *  net.minecraft.util.hit.HitResult
 *  net.minecraft.util.math.BlockPos
 *  net.minecraft.util.math.Box
 *  net.minecraft.util.math.Vec3d
 */
package dev.aicoder.mod.modules.impl.misc;

import dev.aicoder.api.events.eventbus.EventListener;
import dev.aicoder.api.events.impl.UpdateEvent;
import dev.aicoder.api.utils.math.MathUtil;
import dev.aicoder.api.utils.math.Timer;
import dev.aicoder.api.utils.render.Render3DUtil;
import dev.aicoder.api.utils.render.TextUtil;
import dev.aicoder.api.utils.world.BlockPosX;
import dev.aicoder.core.impl.CommandManager;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.settings.impl.BindSetting;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.ColorSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class Punctuation
extends Module {
    private final BooleanSetting sound = this.add(new BooleanSetting("Sound", true));
    private final SliderSetting clearTime = this.add(new SliderSetting("ClearTime", 10.0, 0.0, 100.0, 0.1).setSuffix("s"));
    private final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255, 100)));
    private final BindSetting enemySpot = this.add(new BindSetting("EnemySpot", -1));
    private final ConcurrentHashMap<String, Spot> waypoint = new ConcurrentHashMap();
    private boolean pressed = false;

    public Punctuation() {
        super("Punctuation", Module.Category.Misc);
        this.setChinese("\u6807\u70b9");
    }

    @Override
    public void onDisable() {
        this.waypoint.clear();
    }

    @EventListener
    public void onUpdate(UpdateEvent event) {
        this.waypoint.values().removeIf(t -> t.timer.passedS(this.clearTime.getValue()));
        if (this.enemySpot.isPressed() && Punctuation.mc.currentScreen == null) {
            HitResult hitResult;
            if (!this.pressed && (hitResult = mc.getCameraEntity().raycast(256.0, 0.0f, false)) instanceof BlockHitResult) {
                BlockHitResult blockHitResult = (BlockHitResult)hitResult;
                BlockPos pos = blockHitResult.getBlockPos();
                this.waypoint.put("local", new Spot("Local", pos.toImmutable(), this.color.getValue(), new Timer()));
                CommandManager.sendMessage("Marked local spot at §r(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")");
            }
            this.pressed = true;
        } else {
            this.pressed = false;
        }
    }

    @Override
    public void onRender2D(DrawContext context, float tickDelta) {
        for (Spot spot : this.waypoint.values()) {
            Vec3d vector = TextUtil.worldSpaceToScreenSpace(spot.pos.toCenterPos().add(0.0, 1.0, 0.0));
            String text = "\u00a7a" + spot.name + " \u00a7f(" + spot.pos.getX() + ", " + spot.pos.getY() + ", " + spot.pos.getZ() + ")";
            if (!(vector.z > 0.0) || !(vector.z < 1.0)) continue;
            double posX = vector.x;
            double posY = vector.y;
            double endPosX = Math.max(vector.x, vector.z);
            float diff = (float)(endPosX - posX) / 2.0f;
            float textWidth = Punctuation.mc.textRenderer.getWidth(text);
            float tagX = (float)((posX + (double)diff - (double)(textWidth / 4.0f)) * 1.0);
            context.getMatrices().push();
            context.getMatrices().scale(0.5f, 0.5f, 1.0f);
            TextRenderer textRenderer = Punctuation.mc.textRenderer;
            int n = (int)tagX * 2;
            Objects.requireNonNull(Punctuation.mc.textRenderer);
            context.drawText(textRenderer, text, n, (int)(posY - 11.0 + 9.0 * 1.2) * 2, -1, true);
            context.getMatrices().pop();
        }
    }

    @Override
    public void onRender3D(MatrixStack matrixStack) {
        for (Spot spot : this.waypoint.values()) {
            Render3DUtil.drawFill(matrixStack, new Box((double)spot.pos.getX() + 0.25, -60.0, (double)spot.pos.getZ() + 0.25, (double)spot.pos.getX() + 0.75, 320.0, (double)spot.pos.getZ() + 0.75), spot.color);
        }
    }

    private record Spot(String name, BlockPos pos, Color color, Timer timer) {
    }
}
