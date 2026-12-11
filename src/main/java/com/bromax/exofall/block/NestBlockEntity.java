package com.bromax.exofall.block;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.world.MeteorStyle;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Spawning for {@link NestBlock}: every 10-25 s while a player is within 16 blocks, 1-2 of the meteor's bugs crawl
 * out onto free floor within 4 blocks. Stops while 6 bugs are already round it. Not in Peaceful.
 */
public class NestBlockEntity extends TileEntity implements ITickable {
    private static final int SPREAD = 4;   // range, cap and delays: config/ExofallConfig "nests"
    private int delay = 40;

    private static final class Entry {
        final String id;
        final int weight;

        Entry(String id, int weight) {
            this.id = id;
            this.weight = weight;
        }
    }

    private static Entry e(String id, int weight) {
        return new Entry(id, weight);
    }

    static List<Entry> pool(MeteorStyle st) {
        switch (st) {
            case COLONY: return Arrays.asList(e("trapjaw", 30), e("burstling", 25), e("gatehead", 25), e("scentrunner", 20));
            case SWAMP: return Arrays.asList(e("bogspinner", 30), e("glasswing", 20), e("bloodgnat", 15), e("reedmantis", 15));
            case HIVE: return Arrays.asList(e("combwasp", 30), e("stinger", 20), e("propolis_spitter", 20), e("honeyguard", 15), e("waxmite", 15));
            case DESERT: return Arrays.asList(e("tomb_scorpion", 25), e("sanddiver", 20), e("shieldback", 20), e("antlion", 15));
            default: return Arrays.asList(e("pouncer", 25), e("canopy_assassin", 20), e("twigwalker", 20), e("bloommantis", 15), e("lantern_moth", 10));
        }
    }

    @Override
    public void update() {
        if (world.isRemote || --delay > 0 || !(getBlockType() instanceof NestBlock)) return;
        NestBlock nest = (NestBlock) getBlockType();
        Random r = world.rand;
        delay = 40;
        if (world.getDifficulty() == EnumDifficulty.PEACEFUL) return;
        double cx = pos.getX() + 0.5, cy = pos.getY() + 0.5, cz = pos.getZ() + 0.5;
        if (world.getClosestPlayer(cx, cy, cz, ExofallConfig.NEST_RANGE, false) == null) return;
        int near = 0;
        for (Entity en : world.getEntitiesWithinAABB(EntityLiving.class, new AxisAlignedBB(pos).grow(10))) {
            if (BlockUtil.isExofallMob(en)) near++;
        }
        if (near >= ExofallConfig.NEST_CAP) return;
        int lo = ExofallConfig.NEST_DELAY_MIN, hi = Math.max(lo, ExofallConfig.NEST_DELAY_MAX);
        delay = lo + r.nextInt(hi - lo + 1);
        int count = 1 + r.nextInt(2), spawned = 0;
        for (int i = 0; i < count; i++) if (spawnOne(world, pos, pool(nest.style()), r)) spawned++;
        if (spawned > 0) {
            world.playEvent(2004, pos, 0);
            world.playSound(null, pos, SoundEvents.ENTITY_SILVERFISH_AMBIENT, SoundCategory.HOSTILE, 1.0F, 0.6F);
            markDirty();
        } else {
            delay = 60; // no room yet; look again soon
        }
    }

    /** One weighted-random bug on a free cell near the nest. Public for the dungeon self-test. */
    static boolean spawnOne(World world, BlockPos nest, List<Entry> pool, Random r) {
        int total = 0;
        for (Entry e : pool) total += e.weight;
        int roll = r.nextInt(total);
        String id = pool.get(0).id;
        for (Entry e : pool) {
            if ((roll -= e.weight) < 0) { id = e.id; break; }
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            BlockPos p = nest.add(r.nextInt(2 * SPREAD + 1) - SPREAD, r.nextInt(3) - 1, r.nextInt(2 * SPREAD + 1) - SPREAD);
            if (world.getBlockState(p.down()).getBlockFaceShape(world, p.down(), EnumFacing.UP) != BlockFaceShape.SOLID) continue;
            Entity ent = EntityList.createEntityByIDFromName(new ResourceLocation(Exofall.MOD_ID, id), world);
            if (!(ent instanceof EntityLiving)) return false;
            EntityLiving mob = (EntityLiving) ent;
            mob.setLocationAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r.nextFloat() * 360F, 0);
            if (!world.getCollisionBoxes(mob, mob.getEntityBoundingBox()).isEmpty()) continue;
            mob.onInitialSpawn(world.getDifficultyForLocation(p), null);
            world.spawnEntity(mob);
            mob.spawnExplosionParticle();
            return true;
        }
        return false;
    }

    public static boolean spawnFor(World world, BlockPos nest, MeteorStyle style) {
        return spawnOne(world, nest, pool(style), world.rand);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        delay = tag.getInteger("Delay");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Delay", delay);
        return tag;
    }
}
