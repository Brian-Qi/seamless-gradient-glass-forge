package com.ixce.gradientglass.compat;

import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.resources.model.geometry.BakedQuad;

import java.util.IdentityHashMap;

/** Per-thread side table carrying vertex colors from glass models to the vanilla model lighter. */
public final class QuadColors {
    private static final ThreadLocal<IdentityHashMap<BakedQuad, int[]>> COLORS =
            ThreadLocal.withInitial(IdentityHashMap::new);

    private QuadColors() {}

    public static void begin() {
        COLORS.get().clear();
    }

    public static void put(BakedQuad quad, int[] colors) {
        COLORS.get().put(quad, colors.clone());
    }

    public static void apply(BakedQuad quad, QuadInstance instance) {
        int[] colors = COLORS.get().get(quad);
        if (colors == null) return;
        for (int i = 0; i < 4; i++) instance.setColor(i, colors[i]);
    }
}
