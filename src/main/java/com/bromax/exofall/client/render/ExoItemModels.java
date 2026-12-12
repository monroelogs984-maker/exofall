package com.bromax.exofall.client.render;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import java.util.List;

/**
 * The legendary weapons: the 3D model in hand and on the head, the flat icon in inventories, on the
 * ground and in item frames (1.21.1 does this with forge:separate_transforms, which 1.12.2 lacks).
 * Models: item/&lt;name&gt;_3d.json and item/&lt;name&gt;_icon.json.
 */
@SideOnly(Side.CLIENT)
public final class ExoItemModels {
    public static final String[] THREE_D = {
        "glasswing_scythe", "quadblade_of_the_sands", "royal_grandhammer", "serrated_longsword", "trapjaw_pincer",
    };

    private static ModelResourceLocation mrl(String path) {
        return new ModelResourceLocation("exofall:" + path, "inventory");
    }

    /** From ModelRegistryEvent: load both models so the bake has them. */
    public static void registerVariants() {
        for (String n : THREE_D) {
            Item item = ForgeRegistries.ITEMS.getValue(new net.minecraft.util.ResourceLocation("exofall", n));
            if (item != null) ModelLoader.registerItemVariants(item, mrl(n + "_3d"), mrl(n + "_icon"));
        }
    }

    @SubscribeEvent
    public void onBake(ModelBakeEvent event) {
        for (String n : THREE_D) {
            IBakedModel full = event.getModelRegistry().getObject(mrl(n + "_3d"));
            IBakedModel icon = event.getModelRegistry().getObject(mrl(n + "_icon"));
            if (full == null || icon == null) {
                com.bromax.exofall.Exofall.LOGGER.warn("Exofall: missing 3D or icon model for {}", n);
                continue;
            }
            event.getModelRegistry().putObject(mrl(n), new Split(full, icon));
        }
    }

    private static final class Split implements IBakedModel {
        private final IBakedModel full, icon;

        Split(IBakedModel full, IBakedModel icon) {
            this.full = full;
            this.icon = icon;
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
            boolean flat = type == ItemCameraTransforms.TransformType.GUI || type == ItemCameraTransforms.TransformType.GROUND
                    || type == ItemCameraTransforms.TransformType.FIXED;
            return (flat ? icon : full).handlePerspective(type);
        }

        @Override public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) { return icon.getQuads(state, side, rand); }
        @Override public boolean isAmbientOcclusion() { return full.isAmbientOcclusion(); }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean isBuiltInRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleTexture() { return full.getParticleTexture(); }
        @SuppressWarnings("deprecation")
        @Override public ItemCameraTransforms getItemCameraTransforms() { return icon.getItemCameraTransforms(); }
        @Override public ItemOverrideList getOverrides() { return ItemOverrideList.NONE; }
    }
}
