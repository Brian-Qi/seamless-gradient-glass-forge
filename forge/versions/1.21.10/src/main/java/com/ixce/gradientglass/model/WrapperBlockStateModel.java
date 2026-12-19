package com.ixce.gradientglass.model;

import com.ixce.gradientglass.compat.EmittedQuad;
import com.ixce.gradientglass.compat.GeometryEmitter;
import com.ixce.gradientglass.compat.QuadEmitter;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Forge 1.21.10 block state model wrapper. Emits the glass geometry into vanilla
 * {@link BlockModelPart}s whose baked quads carry per-vertex colors.
 */
public abstract class WrapperBlockStateModel implements BlockStateModel {
    public record Context(BlockAndTintGetter view, BlockPos pos, BlockState state) {}

    public static final ModelProperty<Context> CONTEXT = new ModelProperty<>();

    protected final BlockStateModel wrapped;

    protected WrapperBlockStateModel(BlockStateModel wrapped) {
        this.wrapped = wrapped;
    }

    protected abstract void emitQuads(QuadEmitter out, BlockAndTintGetter view, BlockPos pos, BlockState state,
                                      RandomSource random, Predicate<Direction> cullTest,
                                      List<BlockModelPart> wrappedParts);

    protected static void emitWrapped(QuadEmitter out, List<BlockModelPart> parts, Predicate<Direction> cullTest) {
        for (Direction face : Direction.values()) {
            if (cullTest.test(face)) continue;
            emitFace(out, parts, face);
        }
        if (!cullTest.test(null)) emitFace(out, parts, null);
    }

    private static void emitFace(QuadEmitter out, List<BlockModelPart> parts, @Nullable Direction face) {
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

    protected static Predicate<Direction> cullTest(Context ctx) {
        return dir -> dir != null
                && !Block.shouldRenderFace(ctx.state(), ctx.view().getBlockState(ctx.pos().relative(dir)), dir);
    }

    @Override
    public void collectParts(RandomSource random, List<BlockModelPart> parts) {
        wrapped.collectParts(random, parts);
    }

    @Override
    public void collectParts(RandomSource random, List<BlockModelPart> dest, ModelData data,
                             @Nullable ChunkSectionLayer renderType) {
        Context ctx = data.get(CONTEXT);
        if (ctx == null) {
            wrapped.collectParts(random, dest);
            return;
        }

        List<BlockModelPart> wrappedParts = new ArrayList<>();
        wrapped.collectParts(random, wrappedParts);
        GeometryEmitter emitter = new GeometryEmitter();
        emitQuads(emitter, ctx.view(), ctx.pos(), ctx.state(), random, cullTest(ctx), wrappedParts);

        boolean ambientOcclusion = wrappedParts.isEmpty() || wrappedParts.getFirst().useAmbientOcclusion();
        dest.add(buildPart(emitter.quads(), ambientOcclusion, wrapped));
    }

    protected BlockModelPart buildPart(List<EmittedQuad> emitted, boolean ambientOcclusion, BlockStateModel wrapped) {
        Map<Direction, List<BakedQuad>> byFace = new EnumMap<>(Direction.class);
        List<BakedQuad> noFace = new ArrayList<>();
        for (EmittedQuad e : emitted) {
            BakedQuad quad = e.toBakedQuad();
            if (e.face() == null) noFace.add(quad);
            else byFace.computeIfAbsent(e.face(), k -> new ArrayList<>()).add(quad);
        }
        TextureAtlasSprite icon = wrapped.particleIcon();
        return new BlockModelPart() {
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
            public TextureAtlasSprite particleIcon() {
                return icon;
            }
        };
    }

    @Override
    public TextureAtlasSprite particleIcon() {
        return wrapped.particleIcon();
    }

    @Override
    public Collection<ChunkSectionLayer> getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        return List.of(ChunkSectionLayer.TRANSLUCENT);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return data.derive().with(CONTEXT, new Context(level, pos.immutable(), state)).build();
    }
}
