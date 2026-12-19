package com.ixce.gradientglass.mixin;

import com.ixce.gradientglass.model.WrapperBlockStateModel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The moving-piston renderer calls the context-less overload of {@code tesselateBlock}. Feed it
 * the moving block render state as a model context so glass can see its neighbours mid-motion.
 */
@Mixin(ModelBlockRenderer.class)
abstract class ModelBlockRendererMixin {
    @Inject(method = "tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V",
            at = @At("HEAD"), cancellable = true)
    private void gradientglass$tesselateMovingBlock(BlockQuadOutput output, float x, float y, float z,
                                                    BlockAndTintGetter level, BlockPos pos, BlockState state,
                                                    BlockStateModel model, long seed, CallbackInfo ci) {
        if (level instanceof MovingBlockRenderState) {
            ModelData data = ModelData.builder()
                    .with(WrapperBlockStateModel.CONTEXT,
                            new WrapperBlockStateModel.Context(level, pos, state))
                    .build();
            ((ModelBlockRenderer) (Object) this).tesselateBlock(output, x, y, z, level, pos, state, model, seed, data);
            ci.cancel();
        }
    }
}
