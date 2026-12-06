package com.bromax.exofall;

import com.bromax.exofall.block.Stripping;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.ModCreativeTabs;
import com.bromax.exofall.registry.ModEntities;
import com.bromax.exofall.registry.ModItems;
import com.bromax.exofall.registry.ModRecipes;
import com.bromax.exofall.registry.ModWorldgen;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.MinecraftForge;
import org.slf4j.Logger;

@Mod(Exofall.MOD_ID)
public final class Exofall {
    public static final String MOD_ID = "exofall";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Exofall() {
        IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        com.bromax.exofall.network.ExofallNetwork.register();
        ModBlocks.BLOCKS.register(modBus);
        com.bromax.exofall.item.ArmorSet.register(modBus);
        ModItems.ITEMS.register(modBus);
        com.bromax.exofall.registry.ModBlockEntities.TYPES.register(modBus);
        com.bromax.exofall.registry.ModEffects.EFFECTS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModRecipes.MENUS.register(modBus);
        ModWorldgen.STRUCTURE_TYPES.register(modBus);
        ModWorldgen.STRUCTURE_PIECES.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(Stripping::onToolModify);
        MinecraftForge.EVENT_BUS.addListener(ExofallCommands::register);
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ExofallConfig.SPEC);
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, com.bromax.exofall.config.ExofallClientConfig.SPEC);
        LOGGER.info("BROMAX's Exofall loading");
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
