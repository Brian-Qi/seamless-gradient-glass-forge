package com.ixce.gradientglass.compat;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.Nullable;

/** A single quad produced by the glass models, before conversion to a vanilla baked quad. */
public record EmittedQuad(@Nullable Direction face, float[] xs, float[] ys, float[] zs,
                          float[] us, float[] vs, int[] colors, boolean colored,
                          @Nullable TextureAtlasSprite sprite, @Nullable ChunkSectionLayer layer,
                          @Nullable BakedQuad original) {
    public BakedQuad toBakedQuad() {
        if (original != null) return original;
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(face == null ? Direction.UP : face);
        builder.setSprite(sprite);
        builder.setTintIndex(-1);
        builder.setShade(true);
        builder.setHasAmbientOcclusion(true);
        builder.setLightEmission(0);
        float nx = face == null ? 0 : face.getStepX();
        float ny = face == null ? 0 : face.getStepY();
        float nz = face == null ? 0 : face.getStepZ();
        for (int i = 0; i < 4; i++) {
            int c = colors[i];
            builder.addVertex(xs[i], ys[i], zs[i])
                    .setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255)
                    .setUv(us[i], vs[i])
                    .setUv2(0, 0)
                    .setNormal(nx, ny, nz);
        }
        return builder.bakeQuad();
    }
}
