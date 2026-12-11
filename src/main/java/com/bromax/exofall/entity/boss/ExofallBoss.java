package com.bromax.exofall.entity.boss;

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
import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.Hideable;
import com.bromax.exofall.registry.ModBlocks;
import com.bromax.exofall.world.ArenaLayout;




/**
 * Base for the four meteor bosses. Lifecycle:
 * <ol>
 *   <li><b>Dormant</b>: lies still and can't be hurt, at its arena's centre (its "home"), after a sigil opened the seal.</li>
 *   <li><b>Intro</b>: when a player walks into the arena the seal closes behind them and players who haven't seen
 *       this boss's intro get the short cinematic ({@link CinematicPayload}). Can't hurt or be hurt.</li>
 *   <li><b>Fight</b>: {@link #fightTick} runs the boss's own move set. Boss bar for everyone in the arena.</li>
 * </ol>
 * If nobody is left to fight for 10 s the boss heals, goes home and dormant again, and the seal reopens. On death the
 * seal opens for good (a new sigil wakes a new boss). Bosses spawned without an arena (eggs, /summon) skip the
 * dormant and intro steps and treat their spawn point as home.
 *
 * <p>Moves are small state machines: {@link #startMove} sets the move id and triggers its animation on the
 * "action" controller, {@link #tickMove} runs it tick by tick. Every attack has a visible wind-up first.
 */
public abstract class ExofallBoss extends Bug implements IMob, Hideable {
    public static final int DORMANT = 0, INTRO = 1, FIGHT = 2;
    private static final DataParameter<Integer> STATE = EntityDataManager.createKey(ExofallBoss.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> HIDDEN = EntityDataManager.createKey(ExofallBoss.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> ENRAGED = EntityDataManager.createKey(ExofallBoss.class, DataSerializers.BOOLEAN);
    public static final RawAnimation DORMANT_ANIM = RawAnimation.begin().thenLoop("misc.dormant");
    public static final RawAnimation INTRO_ANIM = RawAnimation.begin().thenPlayAndHold("misc.intro");
    public static final int INTRO_TICKS = 100;
    private static final int RESET_AFTER = 200;

    private final BossInfoServer bossBar;
    @Nullable protected BlockPos home;
    @Nullable protected EnumFacing door;
    private int introTicks, idleTicks, retargetIn;
    private final Set<UUID> sawIntro = new HashSet<>();

    protected int move, moveTick;
    protected final int[] cooldowns = new int[8];
    /** Bearing / point fixed when a move starts, so the attack goes where the tell said it would. */
    protected Vec3d lockedPoint = Vec3d.ZERO;
    protected float lockedYaw;

    protected ExofallBoss(World level, BossInfo.Color colour) {
        super(level);
        this.bossBar = new BossInfoServer(getDisplayName(), colour, BossInfo.Overlay.NOTCHED_10);
        this.xpReward = 500;
        this.stepHeight = 1.5F;
        enablePersistence();
    }

    public static AttributeSupplier.Builder bossAttrs(double health, double damage, double armor, double speed) {
        return attrs(health, damage, armor, speed).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.ARMOR_TOUGHNESS, 6);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.dataManager.register(STATE, FIGHT);
        this.dataManager.register(HIDDEN, false);
        this.dataManager.register(ENRAGED, false);
    }

    public int state() {
        return dataManager.get(STATE);
    }

    private void setState(int s) {
        dataManager.set(STATE, s);
    }

    @Override
    public boolean isHidden() {
        return dataManager.get(HIDDEN);
    }

    protected void setHidden(boolean h) {
        dataManager.set(HIDDEN, h);
    }

    /** Second phase: set once below {@link #enrageAt()} health. */
    public boolean enraged() {
        return dataManager.get(ENRAGED);
    }

    protected float enrageAt() {
        return 0.5f;
    }

    /** Called once when the boss drops below {@link #enrageAt()}. */
    protected void onEnrage() {}

    /** Shown under the name in the cinematic. */
    public ITextComponent subtitle() {
        return new TextComponentTranslation("entity." + EntityList.getEntityString(this) + ".subtitle");
    }

    /** Arena this boss guards; the sigil socket sets it. */
    public void setHome(BlockPos centre, @Nullable EnumFacing door, boolean dormant) {
        this.home = centre;
        this.door = door;
        setState(dormant ? DORMANT : FIGHT);
        setHomePosAndDistance(centre, ArenaLayout.INNER_R - 1);
    }

    /** Testing: skip straight to the fight. */
    public void forceFight() {
        setState(FIGHT);
        closeSeal();
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    // ---------------------------------------------------------------- lifecycle

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null) setHome(blockPosition(), null, false);
        for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--;
        bossBar.setPercent(getHealth() / getMaxHealth());
        switch (state()) {
            case DORMANT: {
                getNavigation().stop();
                setTarget(null);
                setDeltaMovement(V.multiply(getDeltaMovement(), 0, 1, 0));
                if (ticksExisted % 10 == 0) {
                    List<EntityPlayer> in = arenaPlayers(ArenaLayout.INNER_R - 2, false);
                    if (!in.isEmpty()) startIntro(in);
                }
            } break;
            case INTRO: {
                getNavigation().stop();
                setDeltaMovement(V.multiply(getDeltaMovement(), 0, 1, 0));
                EntityPlayer p = E.getNearestPlayer(level(), this, 40);
                if (p != null) getLookControl().setLookAt(p, 10, 10);
                closeSeal();
                introTick(introTicks);
                if (++introTicks >= INTRO_TICKS) {
                    setState(FIGHT);
                    idleTicks = 0;
                    level().playSound(null, blockPosition(), SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 3f, 0.6f);
                }
            } break;
            default: {
                if (ticksExisted % 10 == 0) updateBar();
                if (ticksExisted % 20 == 0 && door != null) closeSeal();
                if (!enraged() && getHealth() < getMaxHealth() * enrageAt()) {
                    dataManager.set(ENRAGED, true);
                    onEnrage();
                }
                EntityLivingBase target = pickTarget();
                if (target == null) {
                    if (++idleTicks >= RESET_AFTER && door != null) resetFight();
                } else {
                    idleTicks = 0;
                }
                leash();
                if (move != 0) {
                    tickMove(move, moveTick++, target);
                } else {
                    fightTick(target);
                }
            } break;
        }
    }

    private void startIntro(List<EntityPlayer> players) {
        setState(INTRO);
        introTicks = 0;
        closeSeal();
        boolean anyNew = false;
        for (EntityPlayer p : arenaPlayers(ArenaLayout.INNER_R + 4, false)) {
            if (p instanceof EntityPlayerMP && sawIntro.add(E.getUUID(((EntityPlayerMP) (p))))) {
                anyNew = true;
                BossCinematics.begin(((EntityPlayerMP) (p)), INTRO_TICKS);
                com.bromax.exofall.network.ExoNet.sendCinematic(((EntityPlayerMP) (p)), getId(), INTRO_TICKS);
            }
        }
        if (!anyNew) introTicks = INTRO_TICKS - 25;   // everyone has seen it: just the roar
        level().playSound(null, blockPosition(), SoundEvents.ENTITY_ZOMBIE_BREAK_DOOR_WOOD, SoundCategory.HOSTILE, 2f, 0.8f);
    }

    /** Sounds and effects during the intro (ticks 0..{@link #INTRO_TICKS}). */
    protected void introTick(int t) {
        if (t == 45) level().playSound(null, blockPosition(), SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 3f, 0.5f);
    }

    private void resetFight() {
        setHealth(getMaxHealth());
        clearActivePotions();
        setTarget(null);
        endMove();
        setHidden(false);
        dataManager.set(ENRAGED, false);
        if (home != null) teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        clearBar();
        openSeal();
        setState(DORMANT);
        onReset();
    }

    /** Clean up summons or other fight state when the fight resets. */
    protected void onReset() {}

    private void leash() {
        if (home == null) return;
        double dx = getX() - (home.getX() + 0.5), dz = getZ() - (home.getZ() + 0.5);
        double max = door != null ? ArenaLayout.INNER_R + 3 : 32;
        if (dx * dx + dz * dz > max * max || getY() < home.getY() - 8) {
            teleportTo(home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5);
            endMove();
        }
    }

    private void updateBar() {
        Set<EntityPlayerMP> want = new HashSet<>();
        for (EntityPlayer p : arenaPlayers(ArenaLayout.INNER_R + 6, true)) if (p instanceof EntityPlayerMP) want.add(((EntityPlayerMP) (p)));
        for (EntityPlayerMP p : new ArrayList<>(bossBar.getPlayers())) if (!want.contains(p)) bossBar.removePlayer(p);
        for (EntityPlayerMP p : want) bossBar.addPlayer(p);
    }

    /** Players (any game mode but spectator) within {@code radius} horizontally of home, near the arena floor. */
    protected List<EntityPlayer> arenaPlayers(double radius, boolean includeCreative) {
        BlockPos c = home != null ? home : blockPosition();
        AxisAlignedBB box = new AxisAlignedBB(c).grow(radius, 0, radius).expand(0, ArenaLayout.INNER_V + 2, 0).offset(0, -3, 0).expand(0, 3, 0);
        // Creative players count too: they wake and hold the boss (it targets them, but hittable() keeps its attacks
        // off them). Ignoring them mid-fight made the fight reset every 10 s and re-wake: the boss looked like it respawned.
        return E.getEntitiesOfClass(level(), EntityPlayer.class, box, p -> !p.isSpectator() && E.isAlive(p)
                && E.distanceToSqr(p, c.getX() + 0.5, E.getY(p), c.getZ() + 0.5) <= radius * radius);
    }

    @Nullable
    private EntityLivingBase pickTarget() {
        EntityLivingBase t = getTarget();
        if (t != null && (!E.isAlive(t) || !canTarget(t) || (home != null && door != null && !ArenaLayout.inside(home, E.position(t))))) {
            setTarget(null);
            t = null;
        }
        if (--retargetIn <= 0 || t == null) {
            retargetIn = 40;
            EntityPlayer best = null;
            for (EntityPlayer p : arenaPlayers(ArenaLayout.INNER_R, false)) {
                if (best == null || distanceToSqr(p) < distanceToSqr(best)) best = p;
            }
            if (best != null) t = best;
            else if (t == null && getRevengeTarget() != null && canTarget(getRevengeTarget())) t = getRevengeTarget();
            if (t == null) {   // pets and golems that are after the boss
                BlockPos c = home != null ? home : blockPosition();
                for (EntityLiving m : E.getEntitiesOfClass(level(), EntityLiving.class, ArenaLayout.bounds(c), m -> E.getTarget(m) == this && canTarget(m))) {
                    if (t == null || distanceToSqr(m) < distanceToSqr(t)) t = m;
                }
            }
            setTarget(t);
        }
        return t;
    }

    private boolean canTarget(EntityLivingBase e) {
        if (e instanceof EntityPlayer) return !((EntityPlayer) (e)).isSpectator();
        return !(e instanceof Bug);
    }

    // ---------------------------------------------------------------- seal

    protected void closeSeal() {
        if (home == null || door == null) return;
        IBlockState seal = ModBlocks.SIGIL_SEAL.get().getDefaultState();
        for (BlockPos p : ArenaLayout.seal(home, door)) {
            if (!level().getBlockState(p).getBlock().isReplaceable(level(), p)) continue;
            if (!E.getEntitiesOfClass(level(), EntityLivingBase.class, new AxisAlignedBB(p)).isEmpty()) continue;
            level().setBlockState(p, seal);
            E.sendParticles(level(), EnumParticleTypes.PORTAL, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
        }
    }

    protected void openSeal() {
        if (home == null || door == null) return;
        Arenas.openSeal((World) level(), home, door);
    }

    // ---------------------------------------------------------------- moves

    /** No move running: pick one (via {@link #startMove}) or walk toward the target. */
    protected abstract void fightTick(@Nullable EntityLivingBase target);

    /** Run the current move; call {@link #endMove} when it is done. */
    protected abstract void tickMove(int move, int t, @Nullable EntityLivingBase target);

    protected void startMove(int id, @Nullable String anim) {
        move = id;
        moveTick = 0;
        getNavigation().stop();
        if (anim != null) triggerAnim("action", anim);
    }

    protected void endMove() {
        move = 0;
        moveTick = 0;
    }

    /** Cooldowns run faster once enraged. */
    protected void cooldown(int slot, int ticks) {
        cooldowns[slot] = enraged() ? (int) (ticks * 0.65) : ticks;
    }

    protected boolean ready(int slot) {
        return cooldowns[slot] <= 0;
    }

    protected void faceYaw(float yaw) {
        setYRot(yaw);
        renderYawOffset = yaw;
        rotationYawHead = yaw;
    }

    protected float yawTo(Vec3d p) {
        return (float) (MathHelper.atan2(p.z - getZ(), p.x - getX()) * (float) (180.0 / Math.PI)) - 90f;
    }

    protected Vec3d forward(float yaw) {
        return V.directionFromRotation(0, yaw);
    }

    /** Whether this entity may be hit by the boss's attacks. */
    protected boolean hittable(Entity e) {
        if (e == this || !(e instanceof EntityLivingBase) || !E.isAlive(((EntityLivingBase) (e)))) return false;
        if (e instanceof EntityPlayer) return !((EntityPlayer) (e)).isCreative() && !((EntityPlayer) (e)).isSpectator();
        if (e instanceof EntityLiving && E.getTarget(((EntityLiving) (e))) == this) return true;
        return e instanceof net.minecraft.entity.monster.EntityIronGolem || (e instanceof net.minecraft.entity.passive.EntityTameable && ((net.minecraft.entity.passive.EntityTameable) e).isTamed()) || (e instanceof com.bromax.exofall.entity.mob.pet.Pet && ((com.bromax.exofall.entity.mob.pet.Pet) e).isTamedPet());
    }

    /** Damage everything in a cone in front (yaw), out to range. Returns how many were hit. */
    protected int hitCone(float yaw, double range, double halfAngleDeg, float damage, @Nullable Consumer<EntityLivingBase> extra) {
        Vec3d f = forward(yaw);
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        int n = 0;
        for (EntityLivingBase e : E.getEntitiesOfClass(level(), EntityLivingBase.class, getBoundingBox().grow(range), this::hittable)) {
            Vec3d to = E.position(e).addVector(0, E.getBbHeight(e) / 2, 0).subtract(position().addVector(0, getBbHeight() / 2, 0));
            double dist = Math.sqrt(to.x * to.x + to.z * to.z) - E.getBbWidth(e) / 2 - getBbWidth() / 2;
            if (dist > range) continue;
            Vec3d flat = new Vec3d(to.x, 0, to.z).normalize();
            if (dist > 0.5 && flat.dotProduct(f) < cos) continue;
            if (hurtTarget(e, damage)) {
                n++;
                if (extra != null) extra.accept(e);
            }
        }
        return n;
    }

    /** Damage everything within radius of a point. */
    protected int hitRadius(Vec3d c, double radius, float damage, @Nullable Consumer<EntityLivingBase> extra) {
        int n = 0;
        for (EntityLivingBase e : E.getEntitiesOfClass(level(), EntityLivingBase.class, new AxisAlignedBB(c, c).grow(radius + 1), this::hittable)) {
            if (E.distanceToSqr(E.position(e), c) > (radius + E.getBbWidth(e) / 2) * (radius + E.getBbWidth(e) / 2)) continue;
            if (hurtTarget(e, damage)) {
                n++;
                if (extra != null) extra.accept(e);
            }
        }
        return n;
    }

    protected boolean hurtTarget(EntityLivingBase e, float damage) {
        boolean hit = E.hurt(e, ExoDamage.mobAttack(this), damage * (enraged() ? 1.15f : 1f));
        return hit;
    }

    protected static Consumer<EntityLivingBase> effect(Potion eff, int ticks, int amp) {
        return e -> E.addEffect(e, new PotionEffect(eff, ticks, amp));
    }

    protected static Consumer<EntityLivingBase> knock(ExofallBoss from, double strength, double up) {
        return e -> {
            Vec3d d = E.position(e).subtract(from.position());
            d = new Vec3d(d.x, 0, d.z).normalize().scale(strength);
            E.push(e, d.x, up, d.z);
            e.velocityChanged = true;
        };
    }

    /** Spawns a helper mob next to the boss, already set on the boss's target. */
    @Nullable
    protected <M extends EntityLiving> M summon(EntityType<M> type, Vec3d at, @Nullable EntityLivingBase target) {
        if (!(level() instanceof World)) return null;
        M m = type.create(((World) (level())));
        if (m == null) return null;
        E.moveTo(m, at.x, at.y, at.z, random.nextFloat() * 360, 0);
        m.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(m)), null);
        if (target != null) E.setTarget(m, target);
        ((World) (level())).spawnEntity(m);
        E.sendParticles(((World) (level())), EnumParticleTypes.EXPLOSION_NORMAL, at.x, at.y + 0.5, at.z, 8, 0.3, 0.3, 0.3, 0.02);
        return m;
    }

    /** A point near the boss on the arena floor, a few blocks out in a random direction. */
    protected Vec3d nearbyFloor(double min, double max) {
        double a = random.nextDouble() * Math.PI * 2, r = min + random.nextDouble() * (max - min);
        BlockPos c = home != null ? home : blockPosition();
        Vec3d p = position().addVector(Math.cos(a) * r, 0, Math.sin(a) * r);
        if (home != null && !ArenaLayout.inside(home, p)) p = new Vec3d(c.getX() + 0.5 + Math.cos(a) * 6, c.getY(), c.getZ() + 0.5 + Math.sin(a) * 6);
        return new Vec3d(p.x, c.getY() + 0.1, p.z);
    }

    protected void particlesAt(Particle p, Vec3d at, int n, double spread, double speed) {
        p.send(world, at.x, at.y, at.z, n, spread, spread * 0.4, spread, speed);
    }

    protected void particlesAt(EnumParticleTypes p, Vec3d at, int n, double spread, double speed) {
        particlesAt(Particle.of(p), at, n, spread, speed);
    }

    private void clearBar() {
        for (EntityPlayerMP p : new ArrayList<>(bossBar.getPlayers())) bossBar.removePlayer(p);
    }

    // ---------------------------------------------------------------- rules

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.canHarmInCreative()) return false;
        if (state() != FIGHT) return true;
        return super.isInvulnerableTo(source);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        clearBar();
        openSeal();
    }

    @Override
    public void setDead() {
        clearBar();
        super.setDead();
    }

    @Override
    public void setCustomNameTag(String name) {
        super.setCustomNameTag(name);
        bossBar.setName(getDisplayName());
    }

    @Override
    public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override public boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isNonBoss() { return false; }
    @Override public net.minecraft.entity.Entity changeDimension(int dim, net.minecraftforge.common.util.ITeleporter t) { return null; }
    @Override public boolean startRiding(Entity e, boolean force) { return false; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void collideWithNearbyEntities() {}
    /** Debuffs on a boss last at most 5 s, at most level II. */
    @Override public void addPotionEffect(PotionEffect e) {
        if (e.getPotion().isBadEffect() && e.getDuration() > 100) super.addPotionEffect(new PotionEffect(e.getPotion(), 100, Math.min(1, e.getAmplifier())));
        else super.addPotionEffect(e);
    }

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        switch (state()) {
            case DORMANT: return DORMANT_ANIM;
            case INTRO: return INTRO_ANIM;
            default: return fightAnimation(state);
        }
    }

    protected RawAnimation fightAnimation(AnimationState<? extends Bug> state) {
        return super.baseAnimation(state);
    }

    // ---------------------------------------------------------------- save

    @Override
    public void addAdditionalSaveData(NBTTagCompound tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.setTag("Home", net.minecraft.nbt.NBTUtil.createPosTag(home));
        if (door != null) tag.setString("Door", door.getName());
        tag.setInteger("BossState", state() == INTRO ? DORMANT : state());
        tag.setBoolean("Enraged", enraged());
        NBTTagList saw = new NBTTagList();
        for (UUID u : sawIntro) saw.appendTag(new net.minecraft.nbt.NBTTagString(u.toString()));
        tag.setTag("SawIntro", saw);
    }

    @Override
    public void readAdditionalSaveData(NBTTagCompound tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasKey("Home", 10)) home = net.minecraft.nbt.NBTUtil.getPosFromTag(tag.getCompoundTag("Home"));
        if (tag.hasKey("Door")) door = EnumFacing.byName(tag.getString("Door"));
        if (tag.hasKey("BossState")) setState(tag.getInteger("BossState"));
        dataManager.set(ENRAGED, tag.getBoolean("Enraged"));
        sawIntro.clear();
        NBTTagList sawList = tag.getTagList("SawIntro", 8);
        for (int i = 0; i < sawList.tagCount(); i++) sawIntro.add(UUID.fromString(sawList.getStringTagAt(i)));
        if (home != null) setHomePosAndDistance(home, ArenaLayout.INNER_R - 1);
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }
}
