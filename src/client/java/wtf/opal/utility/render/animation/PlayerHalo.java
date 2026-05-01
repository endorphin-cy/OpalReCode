package wtf.opal.utility.render.animation;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import static wtf.opal.client.Constants.mc;

/**
 * Simple halo renderer. Ported from /main implementation, adapted to the 1.21.x render command queue.
 */
public final class PlayerHalo {

    private static final Identifier HALO_TEXTURE = Identifier.of("opal", "textures/halo/halo.png");
    private static final RenderLayer LAYER = RenderLayer.getEntityTranslucentEmissiveNoOutline(HALO_TEXTURE);

    private PlayerHalo() {
    }

    public static void renderOnEntity(
            final MatrixStack matrices,
            final OrderedRenderCommandQueue queue,
            final AbstractClientPlayerEntity player,
            final float size,
            final float height,
            final float bobAmount,
            final float spinSpeed
    ) {
        if (mc.world == null || mc.player == null || player == null) return;

        final float tickDelta = mc.getRenderTickCounter().getTickProgress(false);
        final float age = player.age + tickDelta;
        final float spin = (age * spinSpeed) % 360.0f;
        final float bob = (float) Math.sin(age * 0.12f) * bobAmount;

        matrices.push();
        matrices.translate(0.0f, player.getHeight() + height + 0.22f + bob, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));

        submitQuad(matrices, queue, size * 1.18f, 0.32f);
        submitQuad(matrices, queue, size, 1.0f);

        matrices.pop();
    }

    private static void submitQuad(final MatrixStack matrices, final OrderedRenderCommandQueue queue, final float size, final float alpha) {
        final float half = size / 2.0f;
        final int a = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));

        queue.submitCustom(matrices, LAYER, (entry, consumer) -> {
            // Full bright; overlay 0.
            final int light = 0x00F000F0;
            final int overlay = 0;

            vertex(consumer, entry, -half, -half, 0.0f, 0.0f, 0.0f, a, light, overlay);
            vertex(consumer, entry, half, -half, 0.0f, 1.0f, 0.0f, a, light, overlay);
            vertex(consumer, entry, half, half, 0.0f, 1.0f, 1.0f, a, light, overlay);
            vertex(consumer, entry, -half, half, 0.0f, 0.0f, 1.0f, a, light, overlay);
        });
    }

    private static void vertex(
            final VertexConsumer consumer,
            final MatrixStack.Entry entry,
            final float x,
            final float y,
            final float z,
            final float u,
            final float v,
            final int alpha,
            final int light,
            final int overlay
    ) {
        consumer.vertex(entry, x, y, z)
                .color(255, 255, 255, alpha)
                .texture(u, v)
                .overlay(overlay)
                .light(light)
                .normal(entry, 0.0f, 1.0f, 0.0f);
    }
}

