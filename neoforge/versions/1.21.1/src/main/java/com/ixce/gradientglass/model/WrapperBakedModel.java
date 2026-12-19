package com.ixce.gradientglass.model;

import com.ixce.gradientglass.compat.EmittedQuad;
import com.ixce.gradientglass.compat.GeometryEmitter;
import com.ixce.gradientglass.compat.QuadEmitter;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Predicate;

/**
 * Forge 1.21.1 baked model wrapper that renders the glass geometry through vanilla baked quads
 * carrying per-vertex colors. The surrounding model data supplies the level position context
 * needed to sample neighboring glass.
 */
public abstract class WrapperBakedModel extends BakedModelWrapper<BakedModel> {
    public record Context(BlockAndTintGetter view, BlockPos pos, BlockState state) {}

    public static final ModelProperty<Context> CONTEXT = new ModelProperty<>();

    @FunctionalInterface
    public interface WrappedQuads {
        void emit(QuadEmitter out, Predicate<Direction> cullTest);
    }

    private final ThreadLocal<Cache> cache = ThreadLocal.withInitial(Cache::new);

    protected WrapperBakedModel(BakedModel originalModel) {
        super(originalModel);
    }

    protected abstract void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                                      RandomSource random, Predicate<Direction> cullTest, WrappedQuads wrappedQuads);

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return data.derive().with(CONTEXT, new Context(level, pos.immutable(), state)).build();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        return ChunkRenderTypeSet.union(originalModel.getRenderTypes(state, rand, data),
                ChunkRenderTypeSet.of(RenderType.translucent()));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData data, @Nullable RenderType renderType) {
        Context ctx = data.get(CONTEXT);
        if (state == null || ctx == null) {
            return originalModel.getQuads(state, side, rand, data, renderType);
        }

        Cache local = cache.get();
        if (!local.matches(this, data, state, renderType)) {
            local.build(this, ctx, state, rand, data, renderType);
        }
        return local.quads(side);
    }

    private static Predicate<Direction> cullTest(Context ctx) {
        return dir -> dir != null
                && !Block.shouldRenderFace(ctx.state(), ctx.view(), ctx.pos(), dir, ctx.pos().relative(dir));
    }

    private void buildQuads(QuadEmitter emitter, Context ctx, BlockState state, RandomSource rand,
                            ModelData data, @Nullable RenderType renderType) {
        WrappedQuads wrapped = (out, cullTest) -> {
            for (Direction face : Direction.values()) {
                if (cullTest.test(face)) continue;
                for (BakedQuad quad : originalModel.getQuads(state, face, rand, data, renderType)) {
                    out.fromBakedQuad(quad);
                    out.cullFace(face);
                    out.emit();
                }
            }
            if (!cullTest.test(null)) {
                for (BakedQuad quad : originalModel.getQuads(state, null, rand, data, renderType)) {
                    out.fromBakedQuad(quad);
                    out.cullFace(null);
                    out.emit();
                }
            }
        };
        emitQuads(emitter, ctx.view(), ctx.pos(), ctx.state(), rand, cullTest(ctx), wrapped);
    }

    private final class Cache {
        Object modelData;
        BlockState state;
        RenderType renderType;
        final EnumMap<Direction, List<BakedQuad>> byFace = new EnumMap<>(Direction.class);
        final List<BakedQuad> noFace = new ArrayList<>();

        boolean matches(WrapperBakedModel model, ModelData data, BlockState state, @Nullable RenderType renderType) {
            return this.modelData == (Object) data && this.state == state && this.renderType == renderType;
        }

        void build(WrapperBakedModel model, Context ctx, BlockState state, RandomSource rand,
                   ModelData data, @Nullable RenderType renderType) {
            this.modelData = data;
            this.state = state;
            this.renderType = renderType;
            byFace.clear();
            noFace.clear();

            GeometryEmitter emitter = new GeometryEmitter();
            model.buildQuads(emitter, ctx, state, rand, data, renderType);
            boolean includeOwn = renderType == null || renderType == RenderType.translucent();
            for (EmittedQuad e : emitter.quads()) {
                if (!includeOwn && e.colored()) continue;
                BakedQuad quad = e.toBakedQuad();
                if (e.face() == null) noFace.add(quad);
                else byFace.computeIfAbsent(e.face(), k -> new ArrayList<>()).add(quad);
            }
        }

        List<BakedQuad> quads(@Nullable Direction side) {
            if (side == null) return noFace;
            return byFace.getOrDefault(side, List.of());
        }
    }
}
