package com.bromax.exofall.entity.mob.pet;

import net.minecraft.inventory.EntityEquipmentSlot;
import com.bromax.exofall.registry.*;
import com.bromax.exofall.block.*;
import com.bromax.exofall.world.*;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import com.bromax.exofall.port.*;
import com.bromax.exofall.port.ai.*;
import com.bromax.exofall.port.ai.Goal.Flag;
import com.bromax.exofall.port.anim.*;
import com.bromax.exofall.entity.mob.*;
import com.bromax.exofall.entity.mob.pet.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import javax.annotation.Nullable;
import java.util.function.*;
import net.minecraft.entity.ai.*;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.pathfinding.*;
import java.util.*;
import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.entity.boss.ExofallBoss;
import com.bromax.exofall.item.ArmorSet;
import com.bromax.exofall.item.BugArmorItem;
import com.bromax.exofall.registry.ModTags;




/**
 * Pet AI, added to every {@link PetPair} bug when it joins a level (so the eight mob classes stay as they were):
 * <ul>
 *   <li>Wild-only goals (hunting players and prey, hiding for an ambush, tending the hive) switch off once tamed.
 *       Fighting back when hurt switches off while the pet is told to Stay.</li>
 *   <li>All pets: Stay, follow the owner (teleporting when far), Crystallized Honey armour regen.</li>
 *   <li>Fighters attack whatever hurts their owner and whatever their owner hits. The Shieldback also taunts.</li>
 *   <li>Helpers: the Nursemaid heals, the Mudgrub digs, the Golden Scarab senses ores and digs up gold.</li>
 * </ul>
 */
public final class PetGoals {
    public static final ResourceLocation MUDGRUB_DIG = Exofall.id("gameplay/mudgrub_dig");
    public static final ResourceLocation SCARAB_DIG = Exofall.id("gameplay/scarab_dig");

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityCreature) || !(((EntityCreature) (event.getEntity())) instanceof Pet)) return;
        if (PetPair.of(E.getType(((EntityCreature) (event.getEntity())))) == null) return;
        install(((EntityCreature) (event.getEntity())), ((Pet) (((EntityCreature) (event.getEntity())))));
        PetStats.apply(((EntityCreature) (event.getEntity())));
    }

    static void install(EntityCreature mob, Pet pet) {
        EntityAITasks goals = mob.tasks, targets = mob.targetTasks;
        for (EntityAITasks.EntityAITaskEntry w : goals.taskEntries) if (w.action instanceof Upkeep) return;   // already done
        PetState st = pet.petState();
        BooleanSupplier wild = () -> !st.tamed;
        BooleanSupplier notStaying = () -> !st.tamed || st.mode != PetState.Mode.STAY;
        gate(goals, g -> g instanceof WildOnly, wild);
        gate(targets, g -> g instanceof NearestAttackableTargetGoal<?>, wild);
        gate(targets, g -> g instanceof HurtByTargetGoal, notStaying);

        PetRole role = PetRole.of(E.getType(mob));
        goals.addTask(0, new StayGoal(mob, st));
        goals.addTask(0, new Upkeep(mob, pet, role));
        goals.addTask(3, new FollowOwnerGoal(mob, pet));
        if (role == PetRole.NURSEMAID) goals.addTask(2, new NurseGoal(mob, pet));
        if (role != null && role.fighter) {
            targets.addTask(1, new OwnerTargetGoal(mob, pet, true));
            targets.addTask(2, new OwnerTargetGoal(mob, pet, false));
        }
    }

    /** Wraps every goal matching {@code which} so it only runs while {@code allowed}. */
    private static void gate(EntityAITasks sel, java.util.function.Predicate<net.minecraft.entity.ai.EntityAIBase> which, BooleanSupplier allowed) {
        List<EntityAITasks.EntityAITaskEntry> found = new ArrayList<>();
        for (EntityAITasks.EntityAITaskEntry w : sel.taskEntries) if (which.test(w.action)) found.add(w);
        for (EntityAITasks.EntityAITaskEntry w : found) {
            sel.removeTask(w.action);
            sel.addTask(w.priority, new Gated(w.action, allowed));
        }
    }

    static final class Gated extends Goal {
        final net.minecraft.entity.ai.EntityAIBase inner;
        private final BooleanSupplier allowed;

        Gated(net.minecraft.entity.ai.EntityAIBase inner, BooleanSupplier allowed) {
            this.inner = inner;
            this.allowed = allowed;
            setMutexBits(inner.getMutexBits());
        }

        @Override public boolean canUse() { return allowed.getAsBoolean() && inner.shouldExecute(); }
        @Override public boolean canContinueToUse() { return allowed.getAsBoolean() && inner.shouldContinueExecuting(); }
        @Override public boolean isInterruptable() { return inner.isInterruptible(); }
        @Override public void start() { inner.startExecuting(); }
        @Override public void stop() { inner.resetTask(); }
        @Override public void tick() { inner.updateTask(); }
    }

    @Nullable
    static ArmorSet armour(EntityLiving mob) {
        return mob.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem() instanceof BugArmorItem ? ((BugArmorItem) (mob.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem())).set() : null;
    }

    // ---------------------------------------------------------------- all pets

    /** Stay: stand (or hover) still. */
    static final class StayGoal extends Goal {
        private final EntityLiving mob;
        private final PetState st;

        StayGoal(EntityLiving mob, PetState st) {
            this.mob = mob;
            this.st = st;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override public boolean canUse() { return st.tamed && st.mode == PetState.Mode.STAY; }
        @Override public void start() { E.getNavigation(mob).stop(); }
        @Override public void tick() { E.getNavigation(mob).stop(); }
    }

    /** Follow: come back when further than followDistance, stop at half of it. */
    static final class FollowOwnerGoal extends Goal {
        private final EntityCreature mob;
        private final Pet pet;
        @Nullable private EntityPlayer owner;
        private int repath;

        FollowOwnerGoal(EntityCreature mob, Pet pet) {
            this.mob = mob;
            this.pet = pet;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean following() {
            PetState st = pet.petState();
            return st.tamed && st.mode == PetState.Mode.FOLLOW && (E.getTarget(mob) == null || !E.isAlive(E.getTarget(mob)));
        }

        @Override
        public boolean canUse() {
            if (!following()) return false;
            owner = Pets.owner(mob, pet);
            double d = ExofallConfig.PET_FOLLOW_DISTANCE;
            return owner != null && !owner.isSpectator() && E.distanceToSqr(mob, owner) > d * d;
        }

        @Override
        public boolean canContinueToUse() {
            double d = ExofallConfig.PET_FOLLOW_DISTANCE / 2;
            return following() && owner != null && E.isAlive(owner) && E.level(owner) == E.level(mob) && E.distanceToSqr(mob, owner) > d * d;
        }

        @Override public void start() { repath = 0; }
        @Override public void stop() { owner = null; E.getNavigation(mob).stop(); }

        @Override
        public void tick() {
            if (owner == null) return;
            E.getLookControl(mob).setLookAt(owner, 10, mob.getVerticalFaceSpeed());
            if (--repath <= 0) {
                repath = 10;
                E.getNavigation(mob).moveTo(owner, 1.2);
            }
        }
    }

    /**
     * Flagless, runs alongside everything: teleport to a far owner, armour upkeep, and each helper's job (Shieldback
     * taunt, Mudgrub dig, Golden Scarab ore sense + dig).
     */
    static final class Upkeep extends Goal {
        private final EntityCreature mob;
        private final Pet pet;
        @Nullable private final PetRole role;
        private int ticks;

        Upkeep(EntityCreature mob, Pet pet, @Nullable PetRole role) {
            this.mob = mob;
            this.pet = pet;
            this.role = role;
        }

        @Override public boolean canUse() { return pet.isTamedPet(); }
        @Override public boolean canContinueToUse() { return pet.isTamedPet(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            if (!(E.level(mob) instanceof World)) return;
            ticks++;
            PetState st = pet.petState();
            EntityPlayer owner = Pets.owner(mob, pet);
            if (owner != null && E.level(owner) == ((World) (E.level(mob))) && st.mode == PetState.Mode.FOLLOW && ticks % 10 == 0) teleportIfFar(owner);
            ArmorSet set = armour(mob);
            int regen = ExofallConfig.PET_HONEY_REGEN_INTERVAL;
            if (set == ArmorSet.CRYSTALLIZED_HONEY && regen > 0 && ticks % regen == 0 && mob.getHealth() < mob.getMaxHealth()) mob.heal(1);
            if (role == null || E.isBaby(mob)) return;
            switch (role) {
                case SHIELDBACK: { if (st.mode != PetState.Mode.STAY && ticks % ExofallConfig.PET_TAUNT_INTERVAL == 0) taunt(((World) (E.level(mob)))); } break;
                case MUDGRUB: { if (job(st, true, ExofallConfig.PET_DIG_INTERVAL) && !dig(((World) (E.level(mob))), MUDGRUB_DIG, true)) st.jobTimer = RETRY; } break;
                case GOLDEN_SCARAB: {
                    int sense = ExofallConfig.PET_SENSE_INTERVAL;
                    if (sense > 0 && ticks % sense == 0 && owner != null && E.level(owner) == ((World) (E.level(mob))) && E.distanceToSqr(mob, owner) < 32 * 32) sense(((World) (E.level(mob))), owner);
                    if (job(st, false, ExofallConfig.PET_NUGGET_INTERVAL) && !dig(((World) (E.level(mob))), SCARAB_DIG, false)) st.nuggetTimer = RETRY;
                } break;
                default: {} break;
            }
        }

        /** Counts down a helper's dig timer; true (and restarts at 75-125% of the interval) when it's time. */
        private boolean job(PetState st, boolean mudgrub, int interval) {
            if (interval <= 0) return false;
            int t = mudgrub ? st.jobTimer : st.nuggetTimer;
            if (t < 0 || t > interval * 2) t = interval / 2 + E.getRandom(mob).nextInt(interval);   // first find comes sooner
            boolean due = --t <= 0;
            if (due) t = interval * 3 / 4 + E.getRandom(mob).nextInt(Math.max(1, interval / 2));
            if (mudgrub) st.jobTimer = t; else st.nuggetTimer = t;
            return due;
        }

        private void teleportIfFar(EntityPlayer owner) {
            double tp = ExofallConfig.PET_TELEPORT_DISTANCE;
            if (tp <= 0 || owner.isSpectator() || E.distanceToSqr(mob, owner) < tp * tp || mob.getLeashed() || mob.isRiding()) return;
            boolean flyer = mob.hasNoGravity();
            for (int i = 0; i < 12; i++) {
                int dx = (E.getRandom(mob).nextInt(7) + (-3)), dz = (E.getRandom(mob).nextInt(7) + (-3));
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                int dy = flyer ? E.getRandom(mob).nextInt(2 - 0 + 1) + 0 : (E.getRandom(mob).nextInt(3) + (-1));
                BlockPos p = E.blockPosition(owner).add(dx, dy, dz);
                if (!flyer && !E.level(mob).getBlockState(p.down()).isSideSolid(E.level(mob), p.down(), EnumFacing.UP)) continue;
                if (E.level(mob).getBlockState(p).getMaterial().isLiquid()) continue;
                Vec3d to = V.atBottomCenterOf(p);
                if (!E.level(mob).getCollisionBoxes(mob, E.getBoundingBox(mob).offset(to.subtract(E.position(mob)))).isEmpty()) continue;
                E.setTarget(mob, null);
                E.moveTo(mob, to.x, to.y, to.z, E.getYRot(mob), E.getXRot(mob));
                E.getNavigation(mob).stop();
                return;
            }
        }

        /** Shieldback: monsters near it that are after its owner (or the owner's pets) come for the Shieldback instead. */
        private void taunt(World level) {
            double r = ExofallConfig.PET_TAUNT_RADIUS;
            if (r <= 0) return;
            boolean bosses = ExofallConfig.PET_TAUNT_BOSSES;
            int n = 0;
            for (EntityLiving m : E.getEntitiesOfClass(level, EntityLiving.class, E.getBoundingBox(mob).grow(r), e -> e instanceof IMob && e != mob && E.isAlive(e))) {
                EntityLivingBase t = E.getTarget(m);
                if (t == null || t == mob || !Pets.sameSide(pet, t)) continue;
                if (!bosses && (m instanceof ExofallBoss || !m.isNonBoss())) continue;
                if (m instanceof Pet && ((Pet) (m)).isTamedPet()) continue;
                E.setTarget(m, mob);
                E.sendParticles(level, EnumParticleTypes.VILLAGER_ANGRY, E.getX(m), E.getEyeY(m) + 0.4, E.getZ(m), 1, 0.1, 0.1, 0.1, 0);
                n++;
            }
            if (n > 0) {
                E.playSound(mob, SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.NEUTRAL, 1.0f, 0.5f);
                if (mob instanceof com.bromax.exofall.port.anim.GeoEntity) ((com.bromax.exofall.port.anim.GeoEntity) mob).triggerAnim("action", "block");
            }
        }

        /** A dig that couldn't happen (in the air, wrong ground) tries again this soon. */
        static final int RETRY = 100;

        /** Rolls a dig loot table at its feet. The Mudgrub only digs in soft ground (dirt, mud, sand, moss, meteor soil). */
        private boolean dig(World level, ResourceLocation table, boolean softOnly) {
            BlockPos below = new BlockPos(mob.posX, mob.posY - 0.2, mob.posZ);   // the supporting block (mud and soul sand are lower than a full block)
            IBlockState ground = level.getBlockState(below);
            if (!E.onGround(mob) || ground.getMaterial() == net.minecraft.block.material.Material.AIR) return false;
            net.minecraft.block.material.Material mat = ground.getMaterial();
            // 1.20's #dirt, sand, meteor soil, mud, clay and #moss_replaceable (which takes in stone)
            if (softOnly && !(mat == net.minecraft.block.material.Material.GROUND || mat == net.minecraft.block.material.Material.GRASS
                    || mat == net.minecraft.block.material.Material.SAND || mat == net.minecraft.block.material.Material.CLAY
                    || ModTags.ALIEN_SOIL.contains(ground.getBlock()) || ground == Palette.MUD || ground.getBlock() == Blocks.STONE)) return false;
            if (!(level instanceof net.minecraft.world.WorldServer)) return false;
            net.minecraft.world.storage.loot.LootContext ctx = new net.minecraft.world.storage.loot.LootContext.Builder((net.minecraft.world.WorldServer) level)
                    .withLootedEntity(mob).build();
            List<ItemStack> loot = level.getLootTableManager().getLootTableFromLocation(table).generateLootForPools(E.getRandom(mob), ctx);
            if (loot.isEmpty()) return true;
            for (ItemStack s : loot) mob.entityDropItem(s, 0.3f);
            E.sendParticles(level, Particle.block(ground), E.getX(mob), E.getY(mob) + 0.1, E.getZ(mob),
                    20, E.getBbWidth(mob) * 0.4, 0.1, E.getBbWidth(mob) * 0.4, 0.1);
            E.playSound(mob, ground.getBlock().getSoundType(ground, level, below, mob).getBreakSound(), SoundCategory.NEUTRAL, 0.8f, 0.9f);
            return true;
        }

        /** Golden Scarab: finds the nearest ore (gold first), tells the owner where, and points with a glint trail. */
        /** Returns the ore it found (null if none). */
        @Nullable
        BlockPos sense(World level, EntityPlayer owner) {
            int r = ExofallConfig.PET_SENSE_RADIUS;
            BlockPos me = E.blockPosition(mob);
            BlockPos best = null;
            boolean bestGold = false;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.getAllInBoxMutable(me.add(-r, -r, -r), me.add(r, r, r))) {
                IBlockState s = level.getBlockState(p);
                String ore = E.oreName(s);
                if (ore == null) continue;
                boolean gold = ore.equals("oreGold");
                double d = p.distanceSq(me);
                if (gold && !bestGold || gold == bestGold && d < bestD) {
                    best = p.toImmutable();
                    bestGold = gold;
                    bestD = d;
                }
            }
            if (best == null) return null;
            BlockPos d = best.subtract(me);
            ITextComponent where = direction(d.getX(), d.getY(), d.getZ());
            owner.sendStatusMessage(new TextComponentTranslation("pet.exofall.scarab.sense", mob.getDisplayName(),
                    E.blockName(level.getBlockState(best)), (int) Math.round(Math.sqrt(bestD)), where), true);
            Vec3d from = E.position(mob).addVector(0, E.getBbHeight(mob) * 0.6, 0), dir = V.atCenterOf(best).subtract(from).normalize();
            for (int i = 1; i <= 8; i++) {
                Vec3d p = from.add(dir.scale(i * 0.4));
                E.sendParticles(level, EnumParticleTypes.VILLAGER_HAPPY, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
            }
            E.playSound(mob, SoundEvents.BLOCK_NOTE_CHIME, SoundCategory.NEUTRAL, 1.0f, 1.5f);
            return best;
        }

        /** "below, north-east" style direction words. */
        static ITextComponent direction(int dx, int dy, int dz) {
            String v = dy < -1 ? "below" : dy > 1 ? "above" : "level";
            String h;
            if (dx * dx + dz * dz <= 2) h = "here";
            else {
                double a = Math.toDegrees(Math.atan2(dx, -dz));   // 0 = north (-z), 90 = east (+x)
                String[] names = {"north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west"};
                h = names[(int) Math.floorMod(Math.round(a / 45.0), 8)];
            }
            return new TextComponentTranslation("pet.exofall.dir." + v, new TextComponentTranslation("pet.exofall.dir." + h));
        }
    }

    // ---------------------------------------------------------------- fighters

    /** Owner-hurt-by (true) or owner-hurt (false): attack whatever is fighting the owner. */
    static final class OwnerTargetGoal extends TargetGoal {
        private final Pet pet;
        private final boolean defend;
        @Nullable private EntityLivingBase found;
        private int lastStamp = Integer.MIN_VALUE;

        OwnerTargetGoal(EntityLiving mob, Pet pet, boolean defend) {
            super(mob, false);
            this.pet = pet;
            this.defend = defend;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            PetState st = pet.petState();
            if (!st.tamed || st.mode == PetState.Mode.STAY) return false;
            EntityPlayer owner = Pets.owner(mob, pet);
            if (owner == null || E.level(owner) != E.level(mob)) return false;
            EntityLivingBase t = defend ? owner.getRevengeTarget() : owner.getLastAttackedEntity();
            int stamp = defend ? owner.getRevengeTimer() : owner.getLastAttackedEntityTime();
            if (t == null || stamp == lastStamp || !E.isAlive(t) || Pets.sameSide(pet, t) || Pets.refuses(pet, t)) return false;
            if (E.distanceToSqr(mob, t) > 32 * 32) return false;
            found = t;
            return canAttack(t, null);
        }

        @Override
        public void start() {
            E.setTarget(mob, found);
            EntityPlayer owner = Pets.owner(mob, pet);
            if (owner != null) lastStamp = defend ? owner.getRevengeTimer() : owner.getLastAttackedEntityTime();
            super.start();
        }

        /** 1.20.1's TargetGoal keeps running on its remembered target after the mob's target is cleared; stop instead. */
        @Override
        public boolean canContinueToUse() {
            return E.getTarget(mob) != null && super.canContinueToUse();
        }
    }

    // ---------------------------------------------------------------- helpers

    /** Nursemaid: flies to the most hurt of her owner and the owner's pets and feeds them wax. */
    static final class NurseGoal extends Goal {
        private final EntityCreature mob;
        private final Pet pet;
        @Nullable private EntityLivingBase patient;
        private int ticks, searchDelay;

        NurseGoal(EntityCreature mob, Pet pet) {
            this.mob = mob;
            this.pet = pet;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean working() {
            return pet.isTamedPet() && pet.petState().mode != PetState.Mode.STAY && !E.isBaby(mob);
        }

        @Override
        public boolean canUse() {
            if (!working() || --searchDelay > 0) return false;
            searchDelay = 10;
            double r = ExofallConfig.PET_HEAL_RANGE;
            patient = E.getEntitiesOfClass(mob.world, EntityLivingBase.class, E.getBoundingBox(mob).grow(r),
                            e -> e != mob && E.isAlive(e) && e.getHealth() < e.getMaxHealth() && Pets.sameSide(pet, e)
                                    && !(e instanceof EntityPlayer && (((EntityPlayer) (e)).isSpectator() || ((EntityPlayer) (e)).isCreative())))
                    .stream().min(Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth())).orElse(null);
            return patient != null;
        }

        @Override
        public boolean canContinueToUse() {
            return working() && patient != null && E.isAlive(patient) && patient.getHealth() < patient.getMaxHealth() && ticks < 400
                    && E.distanceToSqr(mob, patient) < 32 * 32;
        }

        @Override public void start() { ticks = 0; }
        @Override public void stop() { patient = null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            if (patient == null) return;
            ticks++;
            E.getLookControl(mob).setLookAt(patient, 30, 30);
            if (E.distanceTo(mob, patient) > 2.5) {
                E.getMoveControl(mob).setWantedPosition(E.getX(patient), E.getY(patient) + E.getBbHeight(patient) + 0.8, E.getZ(patient), 1.0);
            } else if (ticks % ExofallConfig.PET_HEAL_INTERVAL == 0 && E.level(mob) instanceof World) {
                patient.heal((float) (patient instanceof EntityPlayer ? ExofallConfig.PET_HEAL_PLAYER : ExofallConfig.PET_HEAL_PET));
                if (mob instanceof com.bromax.exofall.port.anim.GeoEntity) ((com.bromax.exofall.port.anim.GeoEntity) (mob)).triggerAnim("action", "tend");
                mob.playSound(SoundEvents.ENTITY_GENERIC_DRINK, 0.8f, 1.3f);
                E.sendParticles(((World) (E.level(mob))), EnumParticleTypes.VILLAGER_HAPPY, E.getX(patient), E.getY(patient) + E.getBbHeight(patient) * 0.6, E.getZ(patient),
                        6, 0.4, 0.4, 0.4, 0);
            }
        }
    }

    private PetGoals() {}
}
