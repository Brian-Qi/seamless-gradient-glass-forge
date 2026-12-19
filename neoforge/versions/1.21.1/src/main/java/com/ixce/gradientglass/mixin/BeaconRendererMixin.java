package com.ixce.gradientglass.mixin;

import com.ixce.gradientglass.config.GlassConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconRenderer.class)
abstract class BeaconRendererMixin {
    @Unique
    private static int gradientglass$drawingBelow;
    @Unique
    private static boolean gradientglass$hasLast;
    @Unique
    private static int gradientglass$lastBottom, gradientglass$lastHeight, gradientglass$lastColor;

    // The beam sections are drawn back to back with increasing bottom offsets; remember the previous
    // section's colour so the next section can fade in from it.
    @Redirect(method = "render(Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;renderBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;FJIII)V"))
    private static void gradientglass$section(PoseStack poses, MultiBufferSource buffers, float partialTick,
                                              long gameTime, int bottom, int height, int color) {
        int below = 0;
        if (GlassConfig.beaconGradient() && gradientglass$hasLast && bottom > 0
                && bottom == gradientglass$lastBottom + gradientglass$lastHeight
                && gradientglass$lastColor != color) {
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
            gradientglass$drawingBelow = 0;
        }
    }

    @Inject(method = "renderPart", at = @At("HEAD"), cancellable = true)
    private static void gradientglass$fade(PoseStack poses, VertexConsumer consumer, int color, int bottom, int top,
                                           float x1, float z1, float x2, float z2, float x3, float z3, float x4, float z4,
                                           float u0, float u1, float topV, float bottomV, CallbackInfo ci) {
        int below = gradientglass$drawingBelow;
        if (below == 0 || top <= bottom) return;
        ci.cancel();
        int lower = color & 0xff000000 | below & 0xffffff;
        int end = bottom + 1;
        float endV = bottomV + (topV - bottomV) / (top - bottom);
        var pose = poses.last();
        gradientglass$face(pose, consumer, lower, color, bottom, end, x1, z1, x2, z2, u0, u1, bottomV, endV);
        gradientglass$face(pose, consumer, lower, color, bottom, end, x4, z4, x3, z3, u0, u1, bottomV, endV);
        gradientglass$face(pose, consumer, lower, color, bottom, end, x2, z2, x4, z4, u0, u1, bottomV, endV);
        gradientglass$face(pose, consumer, lower, color, bottom, end, x3, z3, x1, z1, u0, u1, bottomV, endV);
        if (end == top) return;
        gradientglass$drawingBelow = 0;
        try {
            renderPart(poses, consumer, color, end, top, x1, z1, x2, z2, x3, z3, x4, z4, u0, u1, topV, endV);
        } finally {
            gradientglass$drawingBelow = below;
        }
    }

    @Unique
    private static void gradientglass$face(PoseStack.Pose pose, VertexConsumer consumer, int lower, int upper,
                                           int bottom, int top, float x1, float z1, float x2, float z2,
                                           float u0, float u1, float bottomV, float topV) {
        addVertex(pose, consumer, upper, top, x1, z1, u1, topV);
        addVertex(pose, consumer, lower, bottom, x1, z1, u1, bottomV);
        addVertex(pose, consumer, lower, bottom, x2, z2, u0, bottomV);
        addVertex(pose, consumer, upper, top, x2, z2, u0, topV);
    }

    @Shadow
    private static void renderPart(PoseStack poses, VertexConsumer consumer, int color, int bottom, int top,
                                   float x1, float z1, float x2, float z2, float x3, float z3, float x4, float z4,
                                   float u0, float u1, float topV, float bottomV) {
        throw new AssertionError();
    }

    @Shadow
    private static void addVertex(PoseStack.Pose pose, VertexConsumer consumer, int color, int y,
                                  float x, float z, float u, float v) {
        throw new AssertionError();
    }
}
