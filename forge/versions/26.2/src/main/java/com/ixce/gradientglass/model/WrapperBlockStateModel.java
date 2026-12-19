package com.ixce.gradientglass.model;

import com.ixce.gradientglass.compat.EmittedQuad;
import com.ixce.gradientglass.compat.GeometryEmitter;
import com.ixce.gradientglass.compat.QuadColors;
import com.ixce.gradientglass.compat.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Forge 26.x block state model wrapper that replays the Fabric-era per-position quad emission
 * through vanilla {@link BlockStateModelPart}s and per-vertex {@code QuadInstance} colors.
 */
public abstract class WrapperBlockStateModel implements BlockStateModel {
    public record Context(BlockAndTintGetter view, BlockPos pos, BlockState state) {}

    public static final ModelProperty<Context> CONTEXT = new ModelProperty<>();

    protected final BlockStateModel wrapped;

    protected WrapperBlockStateModel(BlockStateModel wrapped) {
        this.wrapped = wrapped;
    }

    /** Shared emission routine implemented by the glass block/pane models. */
    protected abstract void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                                      RandomSource random, Predicate<Direction> cullTest,
                                      List<BlockStateModelPart> wrappedParts);

    /** Renders the wrapped vanilla model into the compat emitter, honouring the cull test. */
    protected static void emitWrapped(QuadEmitter out, List<BlockStateModelPart> parts, Predicate<Direction> cullTest) {
        for (Direction face : Direction.values()) {
            if (cullTest.test(face)) continue;
            emitFace(out, parts, face);
        }
        if (!cullTest.test(null)) emitFace(out, parts, null);
    }

    private static void emitFace(QuadEmitter out, List<BlockStateModelPart> parts, @Nullable Direction face) {
        for (var part : parts) {
            var quads = part.getQuads(face);
            if (quads == null) continue;
            for (BakedQuad quad : quads) {
                out.fromBakedQuad(quad);
                out.cullFace(face);
                out.emit();
            }
        }
    }

    protected static List<BlockStateModelPart> collectWrapped(BlockStateModel model, RandomSource random) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(random, parts);
        return parts;
    }

    protected static Predicate<Direction> cullTest(Context ctx) {
        return dir -> dir != null
                && !Block.shouldRenderFace(ctx.state(), ctx.view().getBlockState(ctx.pos().relative(dir)), dir);
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        wrapped.collectParts(random, parts);
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts, ModelData data) {
        Context ctx = data.get(CONTEXT);
        if (ctx == null) {
            wrapped.collectParts(random, parts);
            return;
        }

        QuadColors.begin();
        List<BlockStateModelPart> wrappedParts = collectWrapped(wrapped, random);
        GeometryEmitter emitter = new GeometryEmitter();
        emitQuads(emitter, ctx.view(), ctx.pos(), ctx.state(), random, cullTest(ctx), wrappedParts);

        boolean ambientOcclusion = wrappedParts.isEmpty() || wrappedParts.getFirst().useAmbientOcclusion();
        parts.add(buildPart(emitter.quads(), ambientOcclusion, wrapped));
    }

    protected BlockStateModelPart buildPart(List<EmittedQuad> emitted, boolean ambientOcclusion, BlockStateModel wrapped) {
        Map<Direction, List<BakedQuad>> byFace = new EnumMap<>(Direction.class);
        List<BakedQuad> noFace = new ArrayList<>();
        for (EmittedQuad e : emitted) {
            BakedQuad quad = e.toBakedQuad();
            if (e.colored()) QuadColors.put(quad, e.colors());
            if (e.face() == null) noFace.add(quad);
            else byFace.computeIfAbsent(e.face(), k -> new ArrayList<>()).add(quad);
        }
        Material.Baked particle = wrapped.particleMaterial();
        int flags = materialFlags();
        return new BlockStateModelPart() {
            @Override
            public List<BakedQuad> getQuads(@Nullable Direction direction) {
                if (direction == null) return noFace;
                return byFace.getOrDefault(direction, List.of());
            }

            @Override
            public boolean useAmbientOcclusion() {
                return ambientOcclusion;
            }

            @Override
            public Material.Baked particleMaterial() {
                return particle;
            }

            @Override
            public int materialFlags() {
                return flags;
            }
        };
    }

    @Override
    public Material.Baked particleMaterial() {
        return wrapped.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return wrapped.materialFlags() | BakedQuad.FLAG_TRANSLUCENT;
    }

    @Override
    public boolean hasMaterialFlag(int flag) {
        return (materialFlags() & flag) != 0;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return data.derive().with(CONTEXT, new Context(level, pos.immutable(), state)).build();
    }
}
