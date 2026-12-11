package com.bromax.exofall.registry;

import com.bromax.exofall.block.*;
import com.bromax.exofall.block.shape.*;
import com.bromax.exofall.port.DeferredBlock;
import com.bromax.exofall.port.DeferredRegister;
import com.bromax.exofall.world.MeteorStyle;
import com.bromax.exofall.world.Palette;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Meteor stones, woods and plants. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(com.bromax.exofall.Exofall.MOD_ID);

    // ---- stones

    /** Meteor crust. Blast-proof, harder than obsidian; only the Crustbreaker (harvest level 5) mines it. */
    public static final DeferredBlock<Block> SHELLROCK = BLOCKS.register("shellrock", () -> new ExoBlock(Material.ROCK,
            MapColor.BLACK, SoundType.STONE, 60.0F, 3600000.0F) {
        @Override
        public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
            return false;   // dragon- and wither-proof
        }
    }.tool("pickaxe", 5));

    private static ExoBlock chitin() {
        return new ExoBlock(Material.ROCK, MapColor.BROWN, SoundType.STONE, 2.0F, 8.0F).tool("pickaxe", 0);
    }

    public static final DeferredBlock<Block> CHITINSTONE = BLOCKS.register("chitinstone", ModBlocks::chitin);
    public static final DeferredBlock<Block> POLISHED_CHITINSTONE = BLOCKS.register("polished_chitinstone", ModBlocks::chitin);
    public static final DeferredBlock<Block> CHITINSTONE_BRICKS = BLOCKS.register("chitinstone_bricks", ModBlocks::chitin);
    public static final DeferredBlock<ExoPillar> CHITINSTONE_PILLAR = BLOCKS.register("chitinstone_pillar", () -> {
        ExoPillar p = new ExoPillar(Material.ROCK, MapColor.BROWN, SoundType.STONE, 2.0F, 8.0F, false);
        p.setHarvestLevel("pickaxe", 0);
        return p;
    });
    public static final DeferredBlock<ExoStairs> CHITINSTONE_BRICK_STAIRS = BLOCKS.register("chitinstone_brick_stairs",
            () -> new ExoStairs(CHITINSTONE_BRICKS.get().getDefaultState()));
    public static final DeferredBlock<ExoSlab> CHITINSTONE_BRICK_SLAB = BLOCKS.register("chitinstone_brick_slab",
            () -> stoneSlab(new ExoSlab(Material.ROCK, MapColor.BROWN, SoundType.STONE, 2.0F, 8.0F)));
    public static final DeferredBlock<ExoWall> CHITINSTONE_BRICK_WALL = BLOCKS.register("chitinstone_brick_wall",
            () -> { ExoWall w = new ExoWall(CHITINSTONE_BRICKS.get()); w.setHarvestLevel("pickaxe", 0); return w; });
    public static final DeferredBlock<ExoStairs> POLISHED_CHITINSTONE_STAIRS = BLOCKS.register("polished_chitinstone_stairs",
            () -> new ExoStairs(POLISHED_CHITINSTONE.get().getDefaultState()));
    public static final DeferredBlock<ExoSlab> POLISHED_CHITINSTONE_SLAB = BLOCKS.register("polished_chitinstone_slab",
            () -> stoneSlab(new ExoSlab(Material.ROCK, MapColor.BROWN, SoundType.STONE, 2.0F, 8.0F)));

    private static ExoSlab stoneSlab(ExoSlab s) {
        s.setHarvestLevel("pickaxe", 0);
        return s;
    }

    /** Soft glowing soil-stone; the only ground alien plants grow on. */
    public static final DeferredBlock<Block> GLOWMARL = BLOCKS.register("glowmarl",
            () -> new ExoBlock(Material.ROCK, MapColor.DIAMOND, SoundType.STONE, 0.8F, 0.8F).light(6).tool("pickaxe", 0));

    /** 5x5 crafting table for meteor gear; also crafts everything a normal crafting table does. */
    public static final DeferredBlock<ShellrockTableBlock> SHELLROCK_CRAFTING_TABLE = BLOCKS.register("shellrock_crafting_table",
            ShellrockTableBlock::new);

    // ---- mob-made blocks (no items, no drops, they vanish on their own)

    /** Bogspinner web: a cobweb that disappears after 30 s. */
    public static final DeferredBlock<BogsilkWebBlock> BOGSILK_WEB = BLOCKS.register("bogsilk_web", BogsilkWebBlock::new);
    /** Propolis Spitter puddle: slows like honey, gone after 10 s. */
    public static final DeferredBlock<PropolisBlock> PROPOLIS = BLOCKS.register("propolis", PropolisBlock::new);

    // ---- Warrens (dungeons)

    /** One bug nest per meteor: mire nest, brood comb, sand burrow, rotwood hollow, brood mound. */
    public static final Map<MeteorStyle, DeferredBlock<NestBlock>> NESTS = new EnumMap<>(MeteorStyle.class);

    static {
        NESTS.put(MeteorStyle.SWAMP, BLOCKS.register("mire_nest", () -> new NestBlock(MeteorStyle.SWAMP, Material.ROCK, MapColor.BROWN_STAINED_HARDENED_CLAY, SoundType.GROUND)));
        NESTS.put(MeteorStyle.HIVE, BLOCKS.register("brood_comb", () -> new NestBlock(MeteorStyle.HIVE, Material.ROCK, MapColor.ADOBE, SoundType.STONE)));
        NESTS.put(MeteorStyle.DESERT, BLOCKS.register("sand_burrow", () -> new NestBlock(MeteorStyle.DESERT, Material.SAND, MapColor.SAND, SoundType.SAND)));
        NESTS.put(MeteorStyle.RAINFOREST, BLOCKS.register("rotwood_hollow", () -> new NestBlock(MeteorStyle.RAINFOREST, Material.WOOD, MapColor.GREEN_STAINED_HARDENED_CLAY, SoundType.WOOD)));
        NESTS.put(MeteorStyle.COLONY, BLOCKS.register("brood_mound", () -> new NestBlock(MeteorStyle.COLONY, Material.ROCK, MapColor.ORANGE_STAINED_HARDENED_CLAY, SoundType.GROUND)));
    }

    // ---- boss arenas

    public static final DeferredBlock<SealBlock> SIGIL_SEAL = BLOCKS.register("sigil_seal", SealBlock::new);
    /** One socket per meteor kind: sigil_socket_swamp, ... */
    public static final Map<MeteorStyle, DeferredBlock<SigilSocketBlock>> SIGIL_SOCKETS = new EnumMap<>(MeteorStyle.class);

    static {
        for (MeteorStyle st : MeteorStyle.values()) {
            SIGIL_SOCKETS.put(st, BLOCKS.register("sigil_socket_" + st.getSerializedName(), () -> new SigilSocketBlock(st)));
        }
    }

    // ---- woods

    public static final WoodSet STILTREED = new WoodSet(BLOCKS, "stiltreed", MapColor.RED, true);
    public static final WoodSet COMBWOOD = new WoodSet(BLOCKS, "combwood", MapColor.ADOBE, false);
    public static final WoodSet RIBWOOD = new WoodSet(BLOCKS, "ribwood", MapColor.SAND, false);
    public static final WoodSet VEILPINE = new WoodSet(BLOCKS, "veilpine", MapColor.CYAN, true);
    public static final WoodSet CAPWOOD = new WoodSet(BLOCKS, "capwood", MapColor.RED_STAINED_HARDENED_CLAY, true);
    public static final List<WoodSet> WOODS = Arrays.asList(STILTREED, COMBWOOD, RIBWOOD, VEILPINE, CAPWOOD);

    // ---- plants

    // Swamp
    public static final DeferredBlock<HangingPlantBlock> LANTERNPOD = BLOCKS.register("lanternpod", () -> new HangingPlantBlock(SoundType.PLANT, 12, false));
    public static final DeferredBlock<SurfacePadBlock> BLADDERPAD = BLOCKS.register("bladderpad", () -> new SurfacePadBlock(true));
    public static final DeferredBlock<ThornPlantBlock> SNARETONGUE = BLOCKS.register("snaretongue", ThornPlantBlock::new);
    public static final DeferredBlock<AlienDoublePlantBlock> SAPCANE = BLOCKS.register("sapcane", AlienDoublePlantBlock::new);
    public static final DeferredBlock<SurfacePadBlock> DRIFTMOSS = BLOCKS.register("driftmoss", () -> new SurfacePadBlock(false));
    public static final DeferredBlock<HangingPlantBlock> WEEPVINE = BLOCKS.register("weepvine", () -> new HangingPlantBlock(SoundType.PLANT, 0, true));

    // Hive
    public static final DeferredBlock<AlienPlantBlock> NECTAR_BELL = BLOCKS.register("nectar_bell", () -> new AlienPlantBlock(SoundType.PLANT, 4));
    public static final DeferredBlock<AlienPlantBlock> WAXCAP = BLOCKS.register("waxcap", () -> new AlienPlantBlock(SoundType.PLANT, 0));
    public static final DeferredBlock<RoyalAmberBlock> ROYAL_AMBER = BLOCKS.register("royal_amber", RoyalAmberBlock::new);

    // Desert
    public static final DeferredBlock<ThornPlantBlock> DUNESPINE = BLOCKS.register("dunespine", ThornPlantBlock::new);
    public static final DeferredBlock<AlienPlantBlock> NIGHTBLOOM = BLOCKS.register("nightbloom", () -> new AlienPlantBlock(SoundType.PLANT, 5));
    public static final DeferredBlock<RattlegrassBlock> RATTLEGRASS = BLOCKS.register("rattlegrass", RattlegrassBlock::new);

    // Rainforest
    public static final DeferredBlock<AlienDoublePlantBlock> UMBRELLA_FERN = BLOCKS.register("umbrella_fern", AlienDoublePlantBlock::new);
    public static final DeferredBlock<AlienPlantBlock> MISTCAP = BLOCKS.register("mistcap", () -> new AlienPlantBlock(SoundType.PLANT, 3));
    public static final DeferredBlock<HangingPlantBlock> GLOWMOSS_CURTAIN = BLOCKS.register("glowmoss_curtain", () -> new HangingPlantBlock(SoundType.PLANT, 7, true));

    // Colony
    /** The Mortar Mason's temporary wall. */
    public static final DeferredBlock<MortarBlock> ANT_MORTAR = BLOCKS.register("ant_mortar", MortarBlock::new);
    public static final DeferredBlock<HangingPlantBlock> ROOTLACE = BLOCKS.register("rootlace", () -> new HangingPlantBlock(SoundType.PLANT, 0, true));
    public static final DeferredBlock<PuffballBlock> SPOREPUFF = BLOCKS.register("sporepuff", PuffballBlock::new);
    public static final DeferredBlock<AlienPlantBlock> THREADCAP = BLOCKS.register("threadcap", () -> new AlienPlantBlock(SoundType.PLANT, 8));

    // Saplings (only grow on meteor soil)
    public static final DeferredBlock<AlienSaplingBlock> STILTREED_SAPLING = sapling("stiltreed_sapling", AlienSaplingBlock.Species.STILTREED);
    public static final DeferredBlock<AlienSaplingBlock> COMBWOOD_SAPLING = sapling("combwood_sapling", AlienSaplingBlock.Species.COMBWOOD);
    public static final DeferredBlock<AlienSaplingBlock> RIBWOOD_SAPLING = sapling("ribwood_sapling", AlienSaplingBlock.Species.RIBWOOD);
    public static final DeferredBlock<AlienSaplingBlock> VEILPINE_SAPLING = sapling("veilpine_sapling", AlienSaplingBlock.Species.VEILPINE);
    public static final DeferredBlock<AlienSaplingBlock> CAPWOOD_SAPLING = sapling("capwood_sapling", AlienSaplingBlock.Species.CAPWOOD);

    private static DeferredBlock<AlienSaplingBlock> sapling(String id, AlienSaplingBlock.Species species) {
        return BLOCKS.register(id, () -> new AlienSaplingBlock(species));
    }

    static {
        STILTREED.leaves.get().sapling(STILTREED_SAPLING);
        VEILPINE.leaves.get().sapling(VEILPINE_SAPLING);
        CAPWOOD.leaves.get().sapling(CAPWOOD_SAPLING);
    }

    // ---- warded arena blocks
    // Unbreakable twins of every block the boss arenas are built from (dome, floor, porch, pillars, trees), so a
    // fight can't be cheesed by digging in, tunnelling out or walling the boss off. On 1.12.2 the 1.17+ ones copy
    // their Palette stand-in. ArenaGen swaps blocks for their warded twin through WARDED.

    /** A warded block and the block state it copies. */
    public static final class Ward {
        public final Supplier<IBlockState> source;
        public final DeferredBlock<? extends Block> block;

        Ward(Supplier<IBlockState> source, DeferredBlock<? extends Block> block) {
            this.source = source;
            this.block = block;
        }
    }

    public static final List<Ward> WARDED = new ArrayList<>();
    private static final Map<String, Block> WARDED_BY_NAME = new java.util.HashMap<>();

    private static void ward(String name, Supplier<IBlockState> src) {
        DeferredBlock<WardedBlock> b = BLOCKS.register("warded_" + name, () -> new WardedBlock(src.get()));
        WARDED.add(new Ward(src, b));
        WARDED_BY_NAME.put(name, b.get());
    }

    private static void wardPillar(String name, Supplier<IBlockState> src, MapColor color, SoundType sound, int light) {
        DeferredBlock<WardedPillar> b = BLOCKS.register("warded_" + name,
                () -> new WardedPillar(src.get().getMaterial(), color, sound, light));
        WARDED.add(new Ward(src, b));
        WARDED_BY_NAME.put(name, b.get());
    }

    /** The warded twin registered as warded_{@code name}. */
    public static Block warded(String name) {
        return WARDED_BY_NAME.get(name);
    }

    static {
        ward("chitinstone_bricks", () -> CHITINSTONE_BRICKS.get().getDefaultState());
        ward("polished_chitinstone", () -> POLISHED_CHITINSTONE.get().getDefaultState());
        wardPillar("chitinstone_pillar", () -> CHITINSTONE_PILLAR.get().getDefaultState(), MapColor.BROWN, SoundType.STONE, 0);
        ward("mud", () -> Palette.MUD);
        ward("packed_mud", () -> Palette.PACKED_MUD);
        ward("mud_bricks", () -> Palette.MUD_BRICKS);
        ward("honeycomb_block", () -> Palette.HONEYCOMB_BLOCK);
        ward("honey_block", () -> Palette.HONEY_BLOCK);
        ward("sand", () -> Blocks.SAND.getDefaultState());
        ward("red_sand", () -> Palette.RED_SAND);
        wardPillar("bone_block", () -> Blocks.BONE_BLOCK.getDefaultState(), MapColor.SAND, SoundType.STONE, 0);
        ward("moss_block", () -> Palette.MOSS_BLOCK);
        ward("rooted_dirt", () -> Palette.ROOTED_DIRT);
        ward("mossy_stone_bricks", () -> Palette.MOSSY_STONE_BRICKS);
        wardPillar("veilpine_log", () -> VEILPINE.log.get().getDefaultState(), MapColor.CYAN, SoundType.WOOD, 0);
        ward("veilpine_leaves", () -> VEILPINE.leaves.get().getDefaultState());
        ward("verdant_froglight", () -> Palette.VERDANT_FROGLIGHT);
        ward("ochre_froglight", () -> Palette.OCHRE_FROGLIGHT);
        ward("pearlescent_froglight", () -> Palette.PEARLESCENT_FROGLIGHT);
        ward("shroomlight", () -> Palette.SHROOMLIGHT);
        ward("terracotta", () -> Palette.TERRACOTTA);
        ward("brown_terracotta", () -> Palette.BROWN_TERRACOTTA);
    }

    private ModBlocks() {}
}
