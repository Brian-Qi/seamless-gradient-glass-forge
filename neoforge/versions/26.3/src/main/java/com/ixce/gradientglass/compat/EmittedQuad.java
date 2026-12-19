package com.ixce.gradientglass.compat;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

import org.jetbrains.annotations.Nullable;
import java.util.Objects;

/** A single quad produced by the glass models, before conversion to a vanilla baked quad. */
public record EmittedQuad(@Nullable Direction face, float[] xs, float[] ys, float[] zs,
                          float[] us, float[] vs, int[] colors, boolean colored,
                          @Nullable Material.Baked material, @Nullable ChunkSectionLayer layer,
                          @Nullable BakedQuad original) {
    public BakedQuad toBakedQuad() {
        if (original != null) return original;
        Vector3f[] positions = new Vector3f[4];
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            positions[i] = new Vector3f(xs[i], ys[i], zs[i]);
            uv[i] = UVPair.pack(us[i], vs[i]);
        }
        Material.Baked mat = Objects.requireNonNull(material, "glass quad without material");
        MaterialInfo info = MaterialInfo.of(mat, mat.sprite().transparency(), -1, null, 0);
        if (info.layer() != ChunkSectionLayer.TRANSLUCENT) {
            info = new MaterialInfo(info.sprite(), ChunkSectionLayer.TRANSLUCENT, info.itemRenderType(),
                    info.itemGlintRenderType(), info.itemGlintSpecialRenderType(), info.tintIndex(),
                    info.shadeDirectionOverride(), info.lightEmission());
        }
        return new BakedQuad(positions[0], positions[1], positions[2], positions[3],
                uv[0], uv[1], uv[2], uv[3], face, info);
    }
}
