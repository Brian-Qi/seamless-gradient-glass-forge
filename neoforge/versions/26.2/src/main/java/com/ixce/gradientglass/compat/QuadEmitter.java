package com.ixce.gradientglass.compat;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;

public interface QuadEmitter extends MutableQuadView {
    int BAKE_NORMALIZED = 32;
    float CULL_FACE_EPSILON = 0.00001f;

    /** Assigns vertex positions for a square parallel to the given face, in normalized block coordinates. */
    default QuadEmitter square(Direction nominalFace, float left, float bottom, float right, float top, float depth) {
        if (Math.abs(depth) < CULL_FACE_EPSILON) {
            cullFace(nominalFace);
            depth = 0;
        } else {
            cullFace(null);
        }

        nominalFace(nominalFace);
        switch (nominalFace) {
            case UP:
                depth = 1 - depth;
                top = 1 - top;
                bottom = 1 - bottom;
                // fall through
            case DOWN:
                pos(0, left, depth, top);
                pos(1, left, depth, bottom);
                pos(2, right, depth, bottom);
                pos(3, right, depth, top);
                break;
            case EAST:
                depth = 1 - depth;
                left = 1 - left;
                right = 1 - right;
                // fall through
            case WEST:
                pos(0, depth, top, left);
                pos(1, depth, bottom, left);
                pos(2, depth, bottom, right);
                pos(3, depth, top, right);
                break;
            case SOUTH:
                depth = 1 - depth;
                left = 1 - left;
                right = 1 - right;
                // fall through
            case NORTH:
                pos(0, 1 - left, top, depth);
                pos(1, 1 - left, bottom, depth);
                pos(2, 1 - right, bottom, depth);
                pos(3, 1 - right, top, depth);
                break;
        }
        return this;
    }

    @Override
    QuadEmitter pos(int i, float x, float y, float z);

    @Override
    QuadEmitter uv(int i, float u, float v);

    @Override
    QuadEmitter color(int i, int color);

    @Override
    QuadEmitter color(int c0, int c1, int c2, int c3);

    @Override
    QuadEmitter cullFace(Direction face);

    @Override
    QuadEmitter chunkLayer(ChunkSectionLayer layer);

    @Override
    QuadEmitter materialBake(Material.Baked material, int bakeFlags);

    @Override
    QuadEmitter nominalFace(Direction face);

    QuadEmitter fromBakedQuad(BakedQuad quad);

    QuadEmitter pushTransform(QuadTransform transform);

    QuadEmitter popTransform();

    void emit();

    QuadEmitter clear();
}
