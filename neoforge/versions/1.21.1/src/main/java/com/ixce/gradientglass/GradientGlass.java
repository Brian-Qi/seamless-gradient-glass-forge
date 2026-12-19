package com.ixce.gradientglass;

import com.ixce.gradientglass.config.GlassConfig;
import com.ixce.gradientglass.model.GlassBlockModel;
import com.ixce.gradientglass.model.GlassPaneModel;
import com.ixce.gradientglass.model.WrapperBakedModel;
import com.ixce.gradientglass.texture.GlassSprites;
import com.ixce.gradientglass.texture.GlassTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(GradientGlass.MOD_ID)
public final class GradientGlass {
    public static final String MOD_ID = "gradientglass";
    // Blur radius plus face sampling radius.
    public static final int REACH = 2;

    public GradientGlass(IEventBus modEventBus, ModContainer modContainer) {
        GlassConfig.load();
        // Triggers GlassSprites' static initializer, creating the gradientglass:glass sprite source type.
        var ignored = GlassSprites.TYPE;
        modEventBus.addListener(GradientGlass::onModifyBakingResult);
        modEventBus.addListener(GradientGlass::onRegisterSpriteSources);
        NeoForge.EVENT_BUS.addListener(GradientGlass::onLoggingOut);
    }

    private static void onRegisterSpriteSources(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(MOD_ID, "glass"), GlassSprites.TYPE);
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BeaconBeamDyes.clear();
    }

    public static boolean isGlass(BlockState state) {
        return GlassMaterial.of(state) != GlassMaterial.NONE || GlassMaterial.ofPane(state) != GlassMaterial.NONE;
    }

    public static boolean isGradientModel(Object model) {
        return model instanceof GlassBlockModel || model instanceof GlassPaneModel;
    }

    // Vanilla rebuilds only the sections within one block of a change; glass gradients reach further.
    public static void rebuildAround(ClientLevel level, BlockPos pos) {
        Minecraft.getInstance().levelRenderer.setBlocksDirty(
                pos.getX() - REACH, pos.getY() - REACH, pos.getZ() - REACH,
                pos.getX() + REACH, pos.getY() + REACH, pos.getZ() + REACH);
    }

    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        var textures = new GlassTextures.Lazy();
        var models = event.getModels();
        for (Block block : BuiltInRegistries.BLOCK) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                boolean pane = GlassMaterial.ofPane(state) != GlassMaterial.NONE;
                if (!pane && GlassMaterial.of(state) == GlassMaterial.NONE) continue;
                var location = BlockModelShaper.stateToModelLocation(state);
                var model = models.get(location);
                if (model == null || model instanceof WrapperBakedModel) continue;
                models.put(location, pane ? new GlassPaneModel(model, textures) : new GlassBlockModel(model, textures));
            }
        }
    }
}
