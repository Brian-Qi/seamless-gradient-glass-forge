package com.ixce.gradientglass.compat;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Collects quads emitted by the glass models into {@link EmittedQuad} snapshots. */
public final class GeometryEmitter implements QuadEmitter {
    private final List<EmittedQuad> output = new ArrayList<>();
    private final Deque<QuadTransform> transforms = new ArrayDeque<>();
    private final Builder quad = new Builder();

    public List<EmittedQuad> quads() {
        return output;
    }

    @Override
    public GeometryEmitter clear() {
        quad.reset();
        return this;
    }

    @Override
    public float x(int i) {
        return quad.xs[i];
    }

    @Override
    public float y(int i) {
        return quad.ys[i];
    }

    @Override
    public float z(int i) {
        return quad.zs[i];
    }

    @Override
    public GeometryEmitter pos(int i, float x, float y, float z) {
        quad.xs[i] = x;
        quad.ys[i] = y;
        quad.zs[i] = z;
        return this;
    }

    @Override
    public GeometryEmitter uv(int i, float u, float v) {
        quad.us[i] = u;
        quad.vs[i] = v;
        return this;
    }

    @Override
    public GeometryEmitter color(int i, int color) {
        quad.colors[i] = color;
        return this;
    }

    @Override
    public GeometryEmitter color(int c0, int c1, int c2, int c3) {
        quad.colors[0] = c0;
        quad.colors[1] = c1;
        quad.colors[2] = c2;
        quad.colors[3] = c3;
        return this;
    }

    @Override
    public GeometryEmitter cullFace(Direction face) {
        quad.cullFace = face;
        return this;
    }

    @Override
    public Direction cullFace() {
        return quad.cullFace;
    }

    @Override
    public GeometryEmitter chunkLayer(ChunkSectionLayer layer) {
        quad.layer = layer;
        return this;
    }

    @Override
    public ChunkSectionLayer chunkLayer() {
        return quad.layer;
    }

    @Override
    public GeometryEmitter materialBake(Material.Baked material, int bakeFlags) {
        quad.materialBake(material, bakeFlags);
        return this;
    }

    @Override
    public Material.Baked material() {
        return quad.material;
    }

    @Override
    public GeometryEmitter nominalFace(Direction face) {
        quad.face = face;
        return this;
    }

    @Override
    public Direction lightFace() {
        return quad.face;
    }

    @Override
    public QuadEmitter fromBakedQuad(BakedQuad baked) {
        quad.reset();
        quad.face = baked.direction();
        for (int i = 0; i < 4; i++) {
            var pos = baked.position(i);
            quad.xs[i] = pos.x();
            quad.ys[i] = pos.y();
            quad.zs[i] = pos.z();
        }
        quad.original = baked;
        var info = baked.materialInfo();
        if (info != null) {
            quad.layer = info.layer();
            quad.material = new Material.Baked(info.sprite(), info.layer() == ChunkSectionLayer.TRANSLUCENT);
        }
        return this;
    }

    @Override
    public QuadEmitter pushTransform(QuadTransform transform) {
        transforms.push(transform);
        return this;
    }

    @Override
    public QuadEmitter popTransform() {
        transforms.pop();
        return this;
    }

    @Override
    public void emit() {
        var it = transforms.iterator();
        while (it.hasNext()) {
            if (!it.next().transform(quad)) {
                quad.reset();
                return;
            }
        }
        output.add(quad.snapshot());
        quad.reset();
    }

    /** Mutable working quad. */
    private static final class Builder implements MutableQuadView {
        final float[] xs = new float[4], ys = new float[4], zs = new float[4];
        final float[] us = new float[4], vs = new float[4];
        final int[] colors = {0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF};
        Direction face, cullFace;
        ChunkSectionLayer layer;
        Material.Baked material;
        BakedQuad original;

        void reset() {
            for (int i = 0; i < 4; i++) {
                xs[i] = ys[i] = zs[i] = us[i] = vs[i] = 0;
                colors[i] = 0xFFFFFFFF;
            }
            face = cullFace = null;
            layer = null;
            material = null;
            original = null;
        }

        EmittedQuad snapshot() {
            return new EmittedQuad(face, xs.clone(), ys.clone(), zs.clone(), us.clone(), vs.clone(),
                    colors.clone(), original == null, material, layer, original);
        }

        @Override public float x(int i) { return xs[i]; }
        @Override public float y(int i) { return ys[i]; }
        @Override public float z(int i) { return zs[i]; }
        @Override public MutableQuadView pos(int i, float x, float y, float z) { xs[i] = x; ys[i] = y; zs[i] = z; return this; }
        @Override public MutableQuadView uv(int i, float u, float v) { us[i] = u; vs[i] = v; return this; }
        @Override public MutableQuadView color(int i, int color) { colors[i] = color; return this; }
        @Override public MutableQuadView color(int c0, int c1, int c2, int c3) { colors[0] = c0; colors[1] = c1; colors[2] = c2; colors[3] = c3; return this; }
        @Override public MutableQuadView cullFace(Direction f) { cullFace = f; return this; }
        @Override public Direction cullFace() { return cullFace; }
        @Override public MutableQuadView chunkLayer(ChunkSectionLayer l) { layer = l; return this; }
        @Override public ChunkSectionLayer chunkLayer() { return layer; }
        @Override public MutableQuadView materialBake(Material.Baked m, int flags) {
            material = m;
            if (m == null) return this;
            bakeUvs(us, vs, flags, m.sprite());
            return this;
        }
        private static void bakeUvs(float[] us, float[] vs, int flags, TextureAtlasSprite sprite) {
            if ((flags & BAKE_NORMALIZED) == 0) {
                for (int i = 0; i < 4; i++) {
                    us[i] *= 1f / 16f;
                    vs[i] *= 1f / 16f;
                }
            }
            int rotation = flags & 3;
            boolean flipU = (flags & 8) != 0;
            boolean flipV = (flags & 16) != 0;
            for (int i = 0; i < 4; i++) {
                float u = us[i], v = vs[i];
                if (rotation == 1) {
                    float t = u; u = v; v = 1f - t;
                } else if (rotation == 2) {
                    u = 1f - u; v = 1f - v;
                } else if (rotation == 3) {
                    float t = u; u = 1f - v; v = t;
                }
                if (flipU) u = 1f - u;
                if (flipV) v = 1f - v;
                us[i] = sprite.getU(u);
                vs[i] = sprite.getV(v);
            }
        }
        @Override public Material.Baked material() { return material; }
        @Override public MutableQuadView nominalFace(Direction f) { face = f; return this; }
        @Override public Direction lightFace() { return face; }
    }
}
