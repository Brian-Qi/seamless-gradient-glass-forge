package com.ixce.gradientglass;

import java.util.HashMap;
import java.util.List;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;


// Clear glass and panes inside a dyed beacon beam take the beam's color.
public final class BeaconBeamDyes {
    // Read by chunk meshing threads.
    private static final Map<Long, Integer> COLORS = new ConcurrentHashMap<>();
    private static final Map<Long, Map<Long, Integer>> BY_BEACON = new HashMap<>();

    private BeaconBeamDyes() {}

    /** The beam color at a position, or 0. */
    public static int color(int x, int y, int z) {
        return COLORS.getOrDefault(BlockPos.asLong(x, y, z), 0);
    }

    public static void update(ClientLevel level, BlockPos beacon, List<BeaconBlockEntity.BeaconBeamSection> sections) {
    
        Map<Long, Integer> dyed = new HashMap<>();
        var cursor = beacon.mutable();
        int y = beacon.getY();
        int maxY = level.getMaxBuildHeight();
        
        for (int i = 0; i < sections.size(); i++) {
            var section = sections.get(i);
            float[] rgb = section.getColor();
            int color = 0xff000000 | Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
            int top = Math.min(y + section.getHeight(), maxY);
            // The first section is the undyed white beam.
            if (i > 0) {
                for (int cy = y; cy < top; cy++) {
                    var state = level.getBlockState(cursor.setY(cy));
                    if (state.is(Blocks.GLASS) || state.is(Blocks.GLASS_PANE)) dyed.put(cursor.asLong(), color);
                }
            }
            y = top;
        }
        var previous = dyed.isEmpty() ? BY_BEACON.remove(beacon.asLong()) : BY_BEACON.put(beacon.asLong(), dyed);
        if (previous != null) {
            for (long pos : previous.keySet()) {
                if (!dyed.containsKey(pos) && COLORS.remove(pos) != null) GradientGlass.rebuildAround(level, BlockPos.of(pos));
            }
        }
        for (var entry : dyed.entrySet()) {
            if (!Objects.equals(COLORS.put(entry.getKey(), entry.getValue()), entry.getValue())) {
                GradientGlass.rebuildAround(level, BlockPos.of(entry.getKey()));
            }
        }
    }

    public static void remove(ClientLevel level, BlockPos beacon) {
        update(level, beacon, List.of());
    }

    static void clear() {
        COLORS.clear();
        BY_BEACON.clear();
    }
}
