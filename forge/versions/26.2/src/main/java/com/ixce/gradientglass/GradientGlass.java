package com.ixce.gradientglass;

import com.ixce.gradientglass.config.GlassConfig;
import com.ixce.gradientglass.mixin.SpriteSourcesAccessor;
import com.ixce.gradientglass.model.GlassBlockModel;
import com.ixce.gradientglass.model.GlassPaneModel;
import com.ixce.gradientglass.texture.GlassSprites;
import com.ixce.gradientglass.texture.GlassTextures;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GradientGlass.MOD_ID)
public final class GradientGlass {
    public static final String MOD_ID = "gradientglass";
    // Blur radius plus face sampling radius.
    public static final int REACH = 2;

    public GradientGlass(FMLJavaModLoadingContext context) {
        GlassConfig.load();
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> BeaconBeamDyes.clear());
        // Registers the "gradientglass:glass" sprite source type used by assets/minecraft/atlases/blocks.json.
        SpriteSourcesAccessor.gradientglass$idMapper()
                .put(Identifier.fromNamespaceAndPath(MOD_ID, "glass"), GlassSprites.CODEC);
        ModelEvent.ModifyBakingResult.BUS.addListener(GradientGlass::modifyBakingResult);
    }

    public static boolean isGlass(BlockState state) {
        return GlassMaterial.of(state) != GlassMaterial.NONE || GlassMaterial.ofPane(state) != GlassMaterial.NONE;
    }

    public static boolean isGradientModel(Object model) {
        return model instanceof GlassBlockModel || model instanceof GlassPaneModel;
    }

    // Vanilla rebuilds only the sections within one block of a change; glass gradients reach further.
    public static void rebuildAround(ClientLevel level, BlockPos pos) {
        level.setSectionRangeDirty(
                SectionPos.blockToSectionCoord(pos.getX() - REACH),
                SectionPos.blockToSectionCoord(pos.getY() - REACH),
                SectionPos.blockToSectionCoord(pos.getZ() - REACH),
                SectionPos.blockToSectionCoord(pos.getX() + REACH),
                SectionPos.blockToSectionCoord(pos.getY() + REACH),
                SectionPos.blockToSectionCoord(pos.getZ() + REACH));
    }

    private static void modifyBakingResult(ModelEvent.ModifyBakingResult event) {
        var textures = new GlassTextures.Lazy();
        var models = event.getResults().blockStateModels();
        for (var entry : models.entrySet()) {
            var state = entry.getKey();
            var model = entry.getValue();
            if (GlassMaterial.ofPane(state) != GlassMaterial.NONE) {
                entry.setValue(new GlassPaneModel(model, textures));
            } else if (GlassMaterial.of(state) != GlassMaterial.NONE) {
                entry.setValue(new GlassBlockModel(model, textures));
            }
        }
    }
}
