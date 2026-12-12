package com.bromax.exofall;

import com.bromax.exofall.block.Stripping;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.registry.Registration;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;

@Mod(modid = Exofall.MOD_ID, name = "BROMAX's Exofall", version = "1.2.0", acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:geckolib3;required-after:baubles;after:jei;after:patchouli",
        guiFactory = "com.bromax.exofall.client.ConfigGuiFactory")
public final class Exofall {
    public static final String MOD_ID = "exofall";
    public static final Logger LOGGER = LogManager.getLogger("BROMAX's Exofall");

    @Mod.Instance(MOD_ID)
    public static Exofall instance;

    @SidedProxy(clientSide = "com.bromax.exofall.client.ClientProxy", serverSide = "com.bromax.exofall.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        software.bernie.geckolib3.GeckoLib.initialize();
        ExofallConfig.load(new File(event.getModConfigurationDirectory(), "exofall.cfg"));
        MinecraftForge.EVENT_BUS.register(new Registration());
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.registry.ModBiomes());
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.registry.ModEntities());
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.registry.ModEffects());
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.item.ArmorEvents());
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.item.BaubleEvents());
        MinecraftForge.EVENT_BUS.register(new com.bromax.exofall.item.ExofallWeaponItem.Events());
        com.bromax.exofall.network.ExoNet.init();
        com.bromax.exofall.entity.mob.MobSetup.attributes();
        MinecraftForge.EVENT_BUS.register(com.bromax.exofall.entity.boss.BossCinematics.class);
        MinecraftForge.EVENT_BUS.register(com.bromax.exofall.entity.mob.colony.Scent.class);
        MinecraftForge.EVENT_BUS.register(com.bromax.exofall.entity.mob.pet.PetEvents.class);
        MinecraftForge.EVENT_BUS.register(com.bromax.exofall.entity.mob.pet.PetGoals.class);
        MinecraftForge.EVENT_BUS.register(new Stripping());
        MinecraftForge.EVENT_BUS.register(this);
        proxy.preInit(event);
        LOGGER.info("BROMAX's Exofall loading");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.bromax.exofall.world.MeteorGen meteors = new com.bromax.exofall.world.MeteorGen();
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(meteors, 100);
        com.bromax.exofall.entity.mob.MobSetup.spawns();
        com.bromax.exofall.crafting.ShellrockRecipe.load();
        com.bromax.exofall.dev.TickWatchdog.startIfRequested();
        MinecraftForge.TERRAIN_GEN_BUS.register(meteors);
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (MOD_ID.equals(event.getModID())) ExofallConfig.reload();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
