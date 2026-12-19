package com.ixce.gradientglass.compat;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;

/** Minimal quad view/emitter interface used by the glass models. */
public interface MutableQuadView {
    float x(int i);

    float y(int i);

    float z(int i);

    MutableQuadView pos(int i, float x, float y, float z);

    MutableQuadView uv(int i, float u, float v);

    MutableQuadView color(int i, int color);

    MutableQuadView color(int c0, int c1, int c2, int c3);

    MutableQuadView cullFace(Direction face);

    Direction cullFace();

    MutableQuadView chunkLayer(ChunkSectionLayer layer);

    ChunkSectionLayer chunkLayer();

    MutableQuadView materialBake(Material.Baked material, int bakeFlags);

    Material.Baked material();

    MutableQuadView nominalFace(Direction face);

    Direction lightFace();
}
