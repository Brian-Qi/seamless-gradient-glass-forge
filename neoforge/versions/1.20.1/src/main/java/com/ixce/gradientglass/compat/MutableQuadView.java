package com.ixce.gradientglass.compat;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

public interface MutableQuadView {
    int BAKE_NORMALIZED = 32;

    float x(int i);

    float y(int i);

    float z(int i);

    MutableQuadView pos(int i, float x, float y, float z);

    MutableQuadView uv(int i, float u, float v);

    MutableQuadView color(int i, int color);

    MutableQuadView color(int c0, int c1, int c2, int c3);

    MutableQuadView cullFace(Direction face);

    Direction cullFace();

    MutableQuadView renderLayer(RenderType layer);

    RenderType renderLayer();

    MutableQuadView spriteBake(TextureAtlasSprite sprite, int bakeFlags);

    TextureAtlasSprite sprite();

    MutableQuadView nominalFace(Direction face);

    Direction lightFace();
}
