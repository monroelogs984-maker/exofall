package com.bromax.exofall.entity.mob.colony;

import com.bromax.exofall.entity.boss.RedMarshal;
import com.bromax.exofall.item.BaubleSelfTest;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.registry.ModEffects;
import com.bromax.exofall.registry.ModEntities;
import com.bromax.exofall.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;

/** /exofall colonytest: the six ants, the scent trail and the Red Marshal, ticked by hand on a pad 60 blocks up. */
public final class ColonySelfTest {
    public static List<String> run(ServerLevel level, BlockPos at) {
        List<String> out = new ArrayList<>();
        BlockPos o = at.above(60);
        box(level, o);
        BaubleSelfTest.TestPlayer fp = new BaubleSelfTest.TestPlayer(level);
        fp.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        place(fp, o, 0, 6);
        level.addNewPlayer((ServerPlayer) fp);
        try {
            Gatehead g = spawn(level, ModEntities.GATEHEAD.get(), o.offset(0, 1, 0));
            g.setYRot(0);
            g.yBodyRot = 0;
            place(fp, o, 0, 3);
            float front = hurt(level, g, fp, 20);
            place(fp, o, 0, -3);
            float back = hurt(level, g, fp, 20);
            out.add("gatehead: 20 from the front lost " + front + ", from behind " + back + " (front much lower)");
            place(fp, o, 0, 8);
            fp.setHealth(1000);
            g.setHealth(95);
            g.setTarget(fp);
            for (int i = 0; i < 90; i++) {
                if (i < 42) place(fp, o, 0, (int) Math.round(g.getZ() - o.getZ() - 0.5) + 8);   // hold the range until the charge is ready
                tick(g, fp, 1);
            }
            out.add("gatehead charge: player lost " + (1000 - fp.getHealth()));
            g.discard();
            wipe(level, o);

            place(fp, o, 0, 4);
            Scentrunner s = spawn(level, ModEntities.SCENTRUNNER.get(), o.offset(0, 1, -4));
            tick(s, fp, 70);
            boolean marked = Scent.marked(fp);
            s.hurt(level.damageSources().playerAttack(fp), 1000);
            out.add("scentrunner: marked " + marked + ", killed while fleeing -> scent gone " + !Scent.marked(fp) + " (want true, true)");
            wipe(level, o);
            fp.removeAllEffects();
            Scentrunner s2 = spawn(level, ModEntities.SCENTRUNNER.get(), o.offset(0, 1, -4));
            place(fp, o, 0, 4);
            tick(s2, fp, 220);
            AABB near = new AABB(o).inflate(40);
            out.add("scentrunner left alive: gateheads " + level.getEntitiesOfClass(Gatehead.class, near).size()
                    + ", trapjaws " + level.getEntitiesOfClass(Trapjaw.class, near).size() + " (want 1, 1)");
            wipe(level, o);
            fp.removeAllEffects();

            Scent.mark(fp);
            int plain = fp.getEffect(ModEffects.SCENTED.get()).getDuration();
            level.setBlockAndUpdate(o.above(), Blocks.WATER.defaultBlockState());
            place(fp, o, 0, 0);
            fp.refreshFluids();
            Scent.tick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END, fp));
            boolean washed = !Scent.marked(fp);
            level.setBlockAndUpdate(o.above(), Blocks.AIR.defaultBlockState());
            fp.refreshFluids();
            BaubleSelfTest.TestPlayer wearer = new BaubleSelfTest.TestPlayer(level);   // fresh: nothing in its slots yet
            BaubleSelfTest.wearNecklace(wearer, ModItems.MUTE_GLAND.get());
            Scent.mark(wearer);
            var mark = wearer.getEffect(ModEffects.SCENTED.get());
            out.add("scent: " + plain + " ticks, washed by water " + washed + "; Mute Gland worn "
                    + com.bromax.exofall.item.BaubleEvents.wearing(wearer, ModItems.MUTE_GLAND.get()) + ", " + (mark == null ? -1 : mark.getDuration()) + " ticks");

            MortarMason m = spawn(level, ModEntities.MORTAR_MASON.get(), o.offset(0, 1, -2));
            place(fp, o, 0, 3);
            hurt(level, m, fp, 2);
            int walls = 0;
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-6, 1, -6), o.offset(6, 4, 6))) if (level.getBlockState(p).is(ModBlocks.ANT_MORTAR.get())) walls++;
            out.add("mortar mason: wall blocks " + walls + " (want 6)");
            wipe(level, o);

            Trapjaw tj = spawn(level, ModEntities.TRAPJAW.get(), o.offset(0, 1, 0));
            place(fp, o, 0, 2);
            fp.setHealth(1000);
            tj.setTarget(fp);
            tick(tj, fp, 45);
            out.add("trapjaw: player lost " + (1000 - fp.getHealth()));
            wipe(level, o);

            Burstling b = spawn(level, ModEntities.BURSTLING.get(), o.offset(0, 1, 0));
            place(fp, o, 0, 2);
            fp.setHealth(1000);
            b.setTarget(fp);
            tick(b, fp, 60);
            out.add("burstling: burst " + b.isRemoved() + ", player lost " + (1000 - fp.getHealth()) + ", effects " + fp.getActiveEffects().size());
            wipe(level, o);
            fp.removeAllEffects();

            level.setBlockAndUpdate(o.offset(0, 6, 0), Blocks.STONE.defaultBlockState());
            CaskAnt c = spawn(level, ModEntities.CASK_ANT.get(), o.offset(0, 1, 0));
            boolean hung = c.hanging();
            fp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            c.mobInteract(fp, InteractionHand.MAIN_HAND);
            boolean nectar = fp.getItemInHand(InteractionHand.MAIN_HAND).is(ModItems.CASK_NECTAR.get());
            c.pack().setItem(5, new ItemStack(Items.DIAMOND, 7));
            CompoundTag tag = new CompoundTag();
            c.addAdditionalSaveData(tag);
            CaskAnt c2 = ModEntities.CASK_ANT.get().create(level);
            c2.readAdditionalSaveData(tag);
            out.add("cask ant: hanging " + hung + ", nectar bottled " + nectar + ", refilling " + !c.full()
                    + ", pack saved " + c2.pack().getItem(5).getCount() + " (want 7)");
            wipe(level, o);
            fp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            for (boolean enraged : new boolean[] {false, true}) {
                RedMarshal r = spawn(level, ModEntities.RED_MARSHAL.get(), o.offset(0, 1, -4));
                place(fp, o, 0, 4);
                r.forceFight();
                if (enraged) r.setHealth(r.getMaxHealth() * 0.3f);
                int hits = 0, hidden = 0;
                List<String> amounts = new ArrayList<>();
                for (int i = 0; i < 900; i++) {
                    fp.setHealth(1000);
                    // stand close for half of each 10 s, far for the other half, so both ranges get used
                    place(fp, o, 0, (i / 100) % 2 == 0 ? 0 : 6);
                    r.setTarget(fp);
                    tick(r, fp, 1);
                    if (r.isInvulnerableTo(level.damageSources().playerAttack(fp))) hidden++;
                    float lost = 1000 - fp.getHealth();
                    if (lost > 0) {
                        hits++;
                        String a = String.valueOf(Math.round(lost));
                        if (!amounts.contains(a)) amounts.add(a);
                    }
                }
                out.add("red marshal" + (enraged ? " enraged" : "") + ": " + hits + " hits in 45 s, damage values " + amounts
                        + ", untouchable ticks " + hidden + ", scentrunners " + level.getEntitiesOfClass(Scentrunner.class, near).size());
                wipe(level, o);
                fp.removeAllEffects();
            }
        } finally {
            wipe(level, o);
            level.removePlayerImmediately((ServerPlayer) fp, Entity.RemovalReason.DISCARDED);
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-14, 0, -14), o.offset(14, 10, 14))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        return out;
    }

    private static void place(BaubleSelfTest.TestPlayer fp, BlockPos o, int x, int z) {
        fp.setPos(o.getX() + 0.5 + x, o.getY() + 1, o.getZ() + 0.5 + z);
    }

    private static float hurt(ServerLevel level, Mob m, BaubleSelfTest.TestPlayer fp, float amount) {
        m.setHealth(m.getMaxHealth());
        m.invulnerableTime = 0;
        m.hurt(level.damageSources().playerAttack(fp), amount);
        return m.getMaxHealth() - m.getHealth();
    }

    private static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, BlockPos p) {
        T m = type.create(level);
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.COMMAND, null, null);
        level.addFreshEntity(m);
        m.setOnGround(true);
        return m;
    }

    private static void tick(Entity e, BaubleSelfTest.TestPlayer fp, int n) {
        for (int i = 0; i < n && !e.isRemoved(); i++) {
            fp.invulnerableTime = 0;
            e.setOldPosAndRot();
            e.tickCount++;
            e.tick();
        }
    }

    private static void box(ServerLevel level, BlockPos o) {
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-14, 0, -14), o.offset(14, 10, 14))) {
            boolean shell = p.getY() == o.getY() || ((Math.abs(p.getX() - o.getX()) == 14 || Math.abs(p.getZ() - o.getZ()) == 14) && p.getY() < o.getY() + 4);
            level.setBlock(p, (shell ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    private static void wipe(ServerLevel level, BlockPos o) {
        for (Entity e : level.getEntitiesOfClass(Mob.class, new AABB(o).inflate(40))) e.discard();
        box(level, o);
    }

    private ColonySelfTest() {}
}
