package com.ixce.gradientglass.mixin;

import com.ixce.gradientglass.config.GlassConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

@Mixin(BeaconRenderer.class)
abstract class BeaconRendererMixin {
    @Unique
    private static float[] gradientglass$drawingBelow;
    @Unique
    private static boolean gradientglass$hasLast;
    @Unique
    private static int gradientglass$lastBottom, gradientglass$lastHeight;
    @Unique
    private static float[] gradientglass$lastColor;

    // The beam sections are drawn back to back with increasing bottom offsets; remember the previous
    // section's colour so the next section can fade in from it.
    @Redirect(method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;renderBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;FJII[F)V"))
    private static void gradientglass$section(PoseStack poses, MultiBufferSource buffers, float partialTick,
                                              long gameTime, int bottom, int height, float[] color) {
        float[] below = null;
        if (GlassConfig.beaconGradient() && gradientglass$hasLast && bottom > 0
                && bottom == gradientglass$lastBottom + gradientglass$lastHeight
                && !Arrays.equals(gradientglass$lastColor, color)) {
            below = gradientglass$lastColor;
        }
        gradientglass$hasLast = true;
        gradientglass$lastBottom = bottom;
        gradientglass$lastHeight = height;
        gradientglass$lastColor = color;
        gradientglass$drawingBelow = below;
        try {
            BeaconRenderer.renderBeaconBeam(poses, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F,
                    gameTime, bottom, height, color, 0.2F, 0.25F);
        } finally {
            gradientglass$drawingBelow = null;
        }
    }

    @Inject(method = "renderPart", at = @At("HEAD"), cancellable = true)
    private static void gradientglass$fade(PoseStack poses, VertexConsumer consumer, float red, float green, float blue,
                                           float alpha, int bottom, int top,
                                           float x1, float z1, float x2, float z2, float x3, float z3,
                                           float x4, float z4, float u0, float u1, float topV, float bottomV,
                                           CallbackInfo ci) {
        float[] below = gradientglass$drawingBelow;
        if (below == null || top <= bottom) return;
        ci.cancel();
        int end = bottom + 1;
        float endV = bottomV + (topV - bottomV) / (top - bottom);
        var pose = poses.last();
        gradientglass$face(pose, consumer, red, green, blue, alpha, below, bottom, end, x1, z1, x2, z2, u0, u1, bottomV, endV);
        gradientglass$face(pose, consumer, red, green, blue, alpha, below, bottom, end, x4, z4, x3, z3, u0, u1, bottomV, endV);
        gradientglass$face(pose, consumer, red, green, blue, alpha, below, bottom, end, x2, z2, x4, z4, u0, u1, bottomV, endV);
        gradientglass$face(pose, consumer, red, green, blue, alpha, below, bottom, end, x3, z3, x1, z1, u0, u1, bottomV, endV);
        if (end == top) return;
        gradientglass$drawingBelow = null;
        try {
            renderPart(poses, consumer, red, green, blue, alpha, end, top, x1, z1, x2, z2, x3, z3, x4, z4, u0, u1, topV, endV);
        } finally {
            gradientglass$drawingBelow = below;
        }
    }

    @Unique
    private static void gradientglass$face(PoseStack.Pose pose, VertexConsumer consumer, float red, float green, float blue,
                                           float alpha, float[] lower, int bottom, int top,
                                           float x1, float z1, float x2, float z2,
                                           float u0, float u1, float bottomV, float topV) {
        gradientglass$vertex(pose, consumer, red, green, blue, alpha, top, x1, z1, u1, topV);
        gradientglass$vertex(pose, consumer, lower[0], lower[1], lower[2], alpha, bottom, x1, z1, u1, bottomV);
        gradientglass$vertex(pose, consumer, lower[0], lower[1], lower[2], alpha, bottom, x2, z2, u0, bottomV);
        gradientglass$vertex(pose, consumer, red, green, blue, alpha, top, x2, z2, u0, topV);
    }

    @Unique
    private static void gradientglass$vertex(PoseStack.Pose pose, VertexConsumer consumer, float red, float green, float blue,
                                             float alpha, int y, float x, float z, float u, float v) {
        consumer.vertex(pose.pose(), x, (float) y, z)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Shadow
    private static void renderPart(PoseStack poses, VertexConsumer consumer, float red, float green, float blue, float alpha,
                                   int bottom, int top, float x1, float z1, float x2, float z2,
                                   float x3, float z3, float x4, float z4,
                                   float u0, float u1, float topV, float bottomV) {
        throw new AssertionError();
    }
}
