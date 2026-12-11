package com.bromax.exofall.registry;

import com.bromax.exofall.block.shape.*;
import com.bromax.exofall.port.DeferredBlock;
import com.bromax.exofall.port.DeferredRegister;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

/** One alien wood: logs, wood, planks and the usual planks family. Leaves only for woods that have them. */
public final class WoodSet {
    public final String name;
    public final DeferredBlock<ExoPillar> log, wood, strippedLog, strippedWood;
    public final DeferredBlock<Block> planks;
    public final DeferredBlock<ExoStairs> stairs;
    public final DeferredBlock<ExoSlab> slab;
    public final DeferredBlock<ExoFence> fence;
    public final DeferredBlock<ExoFenceGate> fenceGate;
    public final DeferredBlock<ExoDoor> door;
    public final DeferredBlock<ExoTrapdoor> trapdoor;
    public final DeferredBlock<ExoButton> button;
    public final DeferredBlock<ExoPressurePlate> pressurePlate;
    public final DeferredBlock<ExoLeaves> leaves; // null if leafless

    WoodSet(DeferredRegister.Blocks reg, String name, MapColor color, boolean hasLeaves) {
        this.name = name;
        log = reg.register(name + "_log", () -> new ExoPillar(Material.WOOD, color, SoundType.WOOD, 2.0F, 2.0F, true));
        wood = reg.register(name + "_wood", () -> new ExoPillar(Material.WOOD, color, SoundType.WOOD, 2.0F, 2.0F, true));
        strippedLog = reg.register("stripped_" + name + "_log", () -> new ExoPillar(Material.WOOD, color, SoundType.WOOD, 2.0F, 2.0F, true));
        strippedWood = reg.register("stripped_" + name + "_wood", () -> new ExoPillar(Material.WOOD, color, SoundType.WOOD, 2.0F, 2.0F, true));
        planks = reg.register(name + "_planks", () -> new ExoBlock(Material.WOOD, color, SoundType.WOOD, 2.0F, 5.0F).tool("axe", 0));
        stairs = reg.register(name + "_stairs", () -> new ExoStairs(planks.get().getDefaultState()));
        slab = reg.register(name + "_slab", () -> new ExoSlab(Material.WOOD, color, SoundType.WOOD, 2.0F, 5.0F));
        fence = reg.register(name + "_fence", () -> new ExoFence(color));
        fenceGate = reg.register(name + "_fence_gate", ExoFenceGate::new);
        door = reg.register(name + "_door", ExoDoor::new);
        trapdoor = reg.register(name + "_trapdoor", ExoTrapdoor::new);
        button = reg.register(name + "_button", ExoButton::new);
        pressurePlate = reg.register(name + "_pressure_plate", ExoPressurePlate::new);
        leaves = hasLeaves ? reg.register(name + "_leaves", ExoLeaves::new) : null;
    }
}
