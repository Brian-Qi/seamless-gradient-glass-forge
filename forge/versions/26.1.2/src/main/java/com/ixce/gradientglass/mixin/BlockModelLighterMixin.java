package com.ixce.gradientglass.mixin;

import com.ixce.gradientglass.compat.QuadColors;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects the per-vertex gradient colors produced by the glass models into the vanilla quad
 * instance after vanilla has filled in lighting data.
 */
@Mixin(BlockModelLighter.class)
abstract class BlockModelLighterMixin {
    @Inject(method = "prepareQuadAmbientOcclusion", at = @At("TAIL"))
    private static void gradientglass$colorAmbientOcclusion(BlockAndTintGetter level, BlockState state, BlockPos pos,
                                                            BakedQuad quad, QuadInstance instance, CallbackInfo ci) {
        QuadColors.apply(quad, instance);
    }

    @Inject(method = "prepareQuadFlat", at = @At("TAIL"))
    private static void gradientglass$colorFlat(BlockAndTintGetter level, BlockState state, BlockPos pos,
                                                int lightCoords, BakedQuad quad, QuadInstance instance, CallbackInfo ci) {
        QuadColors.apply(quad, instance);
    }
}
