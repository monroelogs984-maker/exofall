package com.bromax.exofall.registry;

import com.bromax.exofall.world.Palette;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** The 1.20.1 block tags, as plain sets (1.12.2 has no block tags). Built on first use, after registration. */
public final class ModTags {
    /** Meteor soil. Alien plants only grow on these, so they never spread in the Overworld. */
    public static final Set<Block> ALIEN_SOIL = new LazySet(() -> set(ModBlocks.GLOWMARL.get()));

    /** Nursemaid's Wax Charm heals its wearer while standing on these (the honey stand-ins and their warded twins). */
    public static final Set<Block> WAX_BLOCKS = new LazySet(() -> set(Palette.HONEY_BLOCK.getBlock(), Palette.HONEYCOMB_BLOCK.getBlock(),
            ModBlocks.warded("honey_block"), ModBlocks.warded("honeycomb_block")));

    /** Leafcutter Charm: its wearer isn't slowed by these (cobwebs). */
    public static final Set<Block> LEAFCUTTER_PASSABLE = new LazySet(() -> set(Blocks.WEB, ModBlocks.BOGSILK_WEB.get()));

    /** Leafcutter Charm: its wearer breaks these instantly (leaves, vines, webs, bushes). Leaves are any isLeaves block. */
    public static final Set<Block> LEAFCUTTER_CUTTABLE = new LazySet(() -> set(Blocks.WEB, Blocks.VINE, Blocks.DEADBUSH,
            ModBlocks.WEEPVINE.get(), ModBlocks.BOGSILK_WEB.get()));

    public static boolean isWax(IBlockState state) {
        if (!WAX_BLOCKS.contains(state.getBlock())) return false;
        // stained glass / clay: only the orange ones are honey
        return state.getBlock() instanceof com.bromax.exofall.block.WardedBlock
                || state == Palette.HONEY_BLOCK || state == Palette.HONEYCOMB_BLOCK;
    }

    private static Set<Block> set(Block... blocks) {
        Set<Block> s = new HashSet<>();
        Collections.addAll(s, blocks);
        return s;
    }

    /** A set filled on first use (blocks don't exist yet when this class loads). */
    private static final class LazySet extends java.util.AbstractSet<Block> {
        private final java.util.function.Supplier<Set<Block>> init;
        private Set<Block> value;

        LazySet(java.util.function.Supplier<Set<Block>> init) {
            this.init = init;
        }

        private Set<Block> v() {
            if (value == null) value = init.get();
            return value;
        }

        @Override
        public boolean contains(Object o) {
            return v().contains(o);
        }

        @Override
        public java.util.Iterator<Block> iterator() {
            return v().iterator();
        }

        @Override
        public int size() {
            return v().size();
        }
    }

    private ModTags() {}
}
