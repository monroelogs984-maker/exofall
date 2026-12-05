package com.bromax.exofall.client.showcase;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.entity.mob.pet.Pet;
import com.bromax.exofall.entity.mob.pet.Pets;
import com.bromax.exofall.item.ArmorSet;
import com.bromax.exofall.registry.ModEntities;
import com.bromax.exofall.registry.ModItems;
import com.bromax.exofall.world.ArenaGen;
import com.bromax.exofall.world.MeteorPiece;
import com.bromax.exofall.world.MeteorStyle;
import com.bromax.exofall.world.dungeon.Dungeon;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * CurseForge art capture (dev only): {@code ./gradlew runClient -PexofallShowcase [-PexofallShowcaseOnly=<shot part>]}.
 * Creates world {@code exofall_showcase} (fixed seed; delete runs/client/saves/exofall_showcase for a clean run), goes
 * fullscreen, finds one meteor of each kind, then per shot: stages NoAI mobs, puts the spectator camera in place, waits
 * for chunks to render and saves screenshots/exofall_showcase/&lt;shot&gt;.png (full window). Clips save every render
 * frame to &lt;shot&gt;/NNNNN.png plus times.txt. HUD, hand and name tags are hidden. Quits when done.
 */
public final class Showcase {
    public static final boolean ENABLED = Boolean.getBoolean("exofall.showcase");
    private static final String ONLY = System.getProperty("exofall.showcase.only", "");
    private static final String WORLD = "exofall_showcase";
    private static final String TAG = "exofall_showcase";

    /** A shot: setup runs on the server thread and returns the camera; clipTicks > 0 records frames instead of a still. */
    private record Shot(String name, java.util.function.Function<ServerContext, Camera> setup, int settle, int clipTicks,
                        Consumer<ServerContext> clipTick) {}
    record Camera(Vec3 eye, Vec3 lookAt) {}

    static final class ServerContext {
        ServerLevel level;
        ServerPlayer player;
        int clipTick;
        final Map<MeteorStyle, MeteorPiece> meteors = new EnumMap<>(MeteorStyle.class);
        final List<Mob> actors = new ArrayList<>();
    }

    private final ServerContext ctx = new ServerContext();
    private final List<Shot> shots = new ArrayList<>();
    private boolean started, hideHud, recording;
    private int tick, shotIndex = -1, waitTicks, frame;
    private volatile boolean serverBusy, located;
    private long recordStart;
    private File clipDir;
    private StringBuilder times;

    public static void register() {
        if (ENABLED) NeoForge.EVENT_BUS.register(new Showcase());
    }

    // ---------------------------------------------------------------- world

    @SubscribeEvent
    public void onScreenOpening(ScreenEvent.Opening event) {
        if (started || !(event.getNewScreen() instanceof TitleScreen)) return;
        started = true;
        Minecraft mc = Minecraft.getInstance();
        mc.tell(() -> {
            if (mc.getLevelSource().levelExists(WORLD)) {
                mc.createWorldOpenFlows().openWorld(WORLD, () -> mc.setScreen(new TitleScreen()));
                return;
            }
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_SENDCOMMANDFEEDBACK).set(false, null);
            rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
            LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.EASY, true, rules,
                    new WorldDataConfiguration(net.minecraft.world.level.DataPackConfig.DEFAULT, FeatureFlags.DEFAULT_FLAGS));
            mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261113L, true, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(),
                    new TitleScreen());
        });
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        mc.getToasts().clear();
        tick++;
        if (tick == 20) {
            mc.options.pauseOnLostFocus = false;
            mc.options.framerateLimit().set(30);
            mc.options.enableVsync().set(false);
            mc.options.bobView().set(false);
            mc.options.fov().set(60);
            mc.options.gamma().set(1.0);
            mc.options.renderDistance().set(16);
            mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
            if (!mc.getWindow().isFullscreen()) mc.getWindow().toggleFullScreen();
            hideHud = true;
            buildShots();
            server(c -> {
                c.level = c.player.serverLevel();
                c.player.setGameMode(GameType.SPECTATOR);
                c.level.setDayTime(6000);
                locate(c);
                located = true;
            });
        }
        if (!located || serverBusy || tick < 60) return;
        if (recording) {
            if (++ctx.clipTick > shots.get(shotIndex).clipTicks()) {
                recording = false;
                try {
                    java.nio.file.Files.writeString(new File(clipDir, "times.txt").toPath(), times.toString());
                } catch (java.io.IOException e) {
                    Exofall.LOGGER.error("[showcase] times", e);
                }
                next();
            } else {
                Shot s = shots.get(shotIndex);
                if (s.clipTick() != null) server(c -> { c.clipTick = ctx.clipTick; s.clipTick().accept(c); });
            }
            return;
        }
        if (shotIndex < 0) {
            next();
            return;
        }
        if (--waitTicks > 0) return;
        if (waitTicks == 0 && !mc.levelRenderer.hasRenderedAllSections()) {
            waitTicks = 1;   // keep waiting for the chunks to finish
            if (tick % 100 == 0) Exofall.LOGGER.info("[showcase] waiting for chunks ({})", shots.get(shotIndex).name());
            return;
        }
        Shot s = shots.get(shotIndex);
        if (s.clipTicks() > 0) {
            clipDir = dir(s.name());
            clipDir.mkdirs();
            times = new StringBuilder();
            frame = 0;
            ctx.clipTick = 0;
            recordStart = Util.getNanos();
            recording = true;
        } else {
            saveFrame(mc, new File(dir(""), s.name() + ".png"));
            Exofall.LOGGER.info("[showcase] saved {}", s.name());
            next();
        }
    }

    private void next() {
        Minecraft mc = Minecraft.getInstance();
        do shotIndex++; while (shotIndex < shots.size() && !ONLY.isEmpty() && !shots.get(shotIndex).name().contains(ONLY));
        if (shotIndex >= shots.size()) {
            Exofall.LOGGER.info("[showcase] done");
            hideHud = false;
            mc.stop();
            return;
        }
        Shot s = shots.get(shotIndex);
        Exofall.LOGGER.info("[showcase] staging {}", s.name());
        server(c -> {
            for (Entity e : c.level.getEntitiesOfClass(Entity.class, c.player.getBoundingBox().inflate(400), e -> e.getTags().contains(TAG)))
                e.discard();
            c.actors.clear();
            Camera cam = s.setup().apply(c);
            boolean inside = !s.name().startsWith("exterior") && !s.name().startsWith("logo");
            if (inside) c.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
            else c.player.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            look(c.player, cam);
        });
        waitTicks = s.settle();
    }

    private void server(Consumer<ServerContext> job) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) return;
        serverBusy = true;
        server.execute(() -> {
            try {
                if (ctx.player == null) ctx.player = server.getPlayerList().getPlayers().getFirst();
                job.accept(ctx);
            } catch (Exception e) {
                Exofall.LOGGER.error("[showcase] server job", e);
            } finally {
                serverBusy = false;
            }
        });
    }

    private static File dir(String sub) {
        File d = new File(Minecraft.getInstance().gameDirectory, "screenshots/exofall_showcase/" + sub);
        d.mkdirs();
        return d;
    }

    // ---------------------------------------------------------------- hiding

    @SubscribeEvent
    public void onRenderGui(RenderGuiEvent.Pre event) {
        if (hideHud) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (hideHud) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onNameTag(RenderNameTagEvent event) {
        if (hideHud) event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
    }

    @SubscribeEvent
    public void onRenderFrame(RenderFrameEvent.Post event) {
        if (!recording) return;
        times.append(frame).append(' ').append((Util.getNanos() - recordStart) / 1_000_000L).append('\n');
        saveFrame(Minecraft.getInstance(), new File(clipDir, String.format("%05d.png", frame++)));
    }

    private static void saveFrame(Minecraft mc, File out) {
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        Util.ioPool().execute(() -> {
            try {
                img.writeToFile(out);
            } catch (java.io.IOException e) {
                Exofall.LOGGER.error("[showcase] frame", e);
            } finally {
                img.close();
            }
        });
    }

    // ---------------------------------------------------------------- server-side staging

    private static void locate(ServerContext c) {
        BlockPos from = c.level.getSharedSpawnPos();
        var reg = c.level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (MeteorStyle st : MeteorStyle.values()) {
            var key = ResourceKey.create(Registries.STRUCTURE, Exofall.id(st.getSerializedName() + "_meteor"));
            var found = c.level.getChunkSource().getGenerator().findNearestMapStructure(c.level, HolderSet.direct(reg.getHolderOrThrow(key)), from, 200, false);
            if (found == null) {
                Exofall.LOGGER.error("[showcase] no {} meteor found", st);
                continue;
            }
            BlockPos p = found.getFirst();
            c.level.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.FULL, true);
            for (var start : c.level.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(p), s -> s == reg.get(key)))
                for (var piece : start.getPieces())
                    if (piece instanceof MeteorPiece m) c.meteors.put(st, m);
            Exofall.LOGGER.info("[showcase] {} meteor at {}", st, c.meteors.containsKey(st) ? c.meteors.get(st).centre() : p);
        }
    }

    private static void look(ServerPlayer p, Camera cam) {
        Vec3 d = cam.lookAt().subtract(cam.eye());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        p.teleportTo(p.serverLevel(), cam.eye().x, cam.eye().y - p.getEyeHeight(), cam.eye().z, yaw, pitch);
        p.setYHeadRot(yaw);
    }

    /** Top of the first solid block at or below y (inside a meteor, so the shell overhead doesn't count). */
    static int floorAt(ServerLevel level, int x, int z, int y) {
        level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int i = 0; i < 80; i++, y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return y + 1;
        }
        return y;
    }

    /** A NoAI actor at (x, z) on the floor under y, facing {@code face}. */
    static Mob actor(ServerContext c, EntityType<?> type, double x, double z, int y, Vec3 face, float lift) {
        Mob m = (Mob) type.create(c.level);
        int fy = floorAt(c.level, (int) Math.floor(x), (int) Math.floor(z), y);
        m.moveTo(x, fy + lift, z, 0, 0);
        Vec3 d = face.subtract(m.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        m.setYRot(yaw);
        m.setYHeadRot(yaw);
        m.setYBodyRot(yaw);
        m.setNoAi(true);
        m.setPersistenceRequired();
        m.addTag(TAG);
        c.level.addFreshEntity(m);
        c.actors.add(m);
        return m;
    }

    /** Point at distance d along the camera's flat view direction, plus side offset s (right is +). */
    static Vec3 ahead(Camera cam, double d, double s) {
        Vec3 f = cam.lookAt().subtract(cam.eye()).multiply(1, 0, 1).normalize();
        Vec3 r = new Vec3(-f.z, 0, f.x);
        return cam.eye().add(f.scale(d)).add(r.scale(s));
    }

    static void trigger(Mob m, String anim) {
        if (m instanceof software.bernie.geckolib.animatable.GeoEntity g) g.triggerAnim("action", anim);
    }

    // ---------------------------------------------------------------- shots

    private void buildShots() {
        // exteriors: from outside the crater rim, looking down at the half-buried meteor
        for (MeteorStyle st : MeteorStyle.values()) {
            shots.add(new Shot("exterior_" + st.getSerializedName(), c -> {
                MeteorPiece m = c.meteors.get(st);
                BlockPos ce = m.centre();
                double r = m.radius();
                double a = Math.toRadians(35 + st.ordinal() * 90);
                double cx = ce.getX() + Math.cos(a) * r * 2.5, cz = ce.getZ() + Math.sin(a) * r * 2.5;
                c.level.getChunk((int) cx >> 4, (int) cz >> 4, ChunkStatus.FULL, true);
                int ground = c.level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) cx, (int) cz);
                double y = Math.max(ground + 30, ce.getY() + r * 1.3);
                return new Camera(new Vec3(cx, y, cz), new Vec3(ce.getX(), ce.getY() - r * 0.1, ce.getZ()));
            }, 200, 0, null));
        }
        // interiors with their bugs
        record Cast(EntityType<?> type, double d, double s, float lift) {}
        Map<MeteorStyle, List<Cast>> casts = new EnumMap<>(MeteorStyle.class);
        casts.put(MeteorStyle.SWAMP, List.of(new Cast(ModEntities.REEDMANTIS.get(), 7, -2.5, 0), new Cast(ModEntities.GLASSWING.get(), 10, 2.5, 3.0f),
                new Cast(ModEntities.BOGSPINNER.get(), 12, -5, 0), new Cast(ModEntities.MUDGRUB.get(), 6, 2, 0), new Cast(ModEntities.BLOODGNAT.get(), 9, 0.5, 2.2f),
                new Cast(ModEntities.BLOODGNAT.get(), 9.5, 1.3, 2.7f), new Cast(ModEntities.BLOODGNAT.get(), 8.8, 1.0, 1.8f)));
        casts.put(MeteorStyle.HIVE, List.of(new Cast(ModEntities.HONEYGUARD.get(), 8, -2, 0), new Cast(ModEntities.COMBWASP.get(), 7, 2.5, 2.0f),
                new Cast(ModEntities.COMBWASP.get(), 9, 4, 3.0f), new Cast(ModEntities.STINGER.get(), 11, 0.5, 2.5f), new Cast(ModEntities.NURSEMAID.get(), 12, -4, 3.5f),
                new Cast(ModEntities.LARVA_COCOON.get(), 6, -4.5, 0)));
        casts.put(MeteorStyle.DESERT, List.of(new Cast(ModEntities.SHIELDBACK.get(), 8, -2, 0), new Cast(ModEntities.TOMB_SCORPION.get(), 10, 3, 0),
                new Cast(ModEntities.ROLLER.get(), 13, -5, 0), new Cast(ModEntities.GOLDEN_SCARAB.get(), 6, 1.5, 0), new Cast(ModEntities.EMBER_BEETLE.get(), 7, 3.5, 0)));
        casts.put(MeteorStyle.RAINFOREST, List.of(new Cast(ModEntities.BLOOMMANTIS.get(), 7, -2.5, 0), new Cast(ModEntities.POUNCER.get(), 9, 2.5, 0),
                new Cast(ModEntities.TWIGWALKER.get(), 12, -4, 0), new Cast(ModEntities.LANTERN_MOTH.get(), 8, 0.5, 2.5f), new Cast(ModEntities.LANTERN_MOTH.get(), 10, -1, 3.2f),
                new Cast(ModEntities.LEAFCUTTER.get(), 6, 2, 0), new Cast(ModEntities.LEAFCUTTER.get(), 6.6, 2.8, 0)));
        casts.put(MeteorStyle.COLONY, List.of(new Cast(ModEntities.GATEHEAD.get(), 7, -2.5, 0), new Cast(ModEntities.TRAPJAW.get(), 8, 2.5, 0),
                new Cast(ModEntities.SCENTRUNNER.get(), 6, 0.5, 0), new Cast(ModEntities.MORTAR_MASON.get(), 11, -5, 0), new Cast(ModEntities.BURSTLING.get(), 6, 3.2, 0),
                new Cast(ModEntities.CASK_ANT.get(), 8, -0.5, 1.5f)));
        for (MeteorStyle st : MeteorStyle.values()) {
            shots.add(new Shot("interior_" + st.getSerializedName(), c -> {
                MeteorPiece m = c.meteors.get(st);
                Camera cam = clearView(c, m, st.ordinal() * 40);
                for (Cast k : casts.get(st)) {
                    Vec3 p = ahead(cam, k.d() * 0.7, k.s() * 0.8);
                    actor(c, k.type(), p.x, p.z, (int) cam.eye().y, cam.eye(), k.lift());
                }
                return cam;
            }, 160, 0, null));
        }
        // the Apex Mantis in its arena, mid-combo (a short clip; the best frame is picked afterwards)
        shots.add(new Shot("boss_apex_mantis", c -> {
            MeteorPiece m = c.meteors.get(MeteorStyle.RAINFOREST);
            BlockPos ac = ArenaGen.centre(m);
            for (Entity e : c.level.getEntitiesOfClass(com.bromax.exofall.entity.boss.ExofallBoss.class, new AABB(ac).inflate(30))) e.discard();
            Vec3 boss = Vec3.atBottomCenterOf(ac);
            Vec3 eye = boss.add(5.8, 1.9, 3.2);
            Mob mantis = actor(c, ModEntities.APEX_MANTIS.get(), boss.x, boss.z, ac.getY() + 2, eye, 0);
            return new Camera(eye, boss.add(0, 2.4, 0));
        }, 120, 90, c -> {
            if (c.clipTick == 10 && !c.actors.isEmpty()) trigger(c.actors.getFirst(), "combo");
        }));
        // the Red Marshal in its arena, sweeping
        shots.add(new Shot("boss_red_marshal", c -> {
            MeteorPiece m = c.meteors.get(MeteorStyle.COLONY);
            BlockPos ac = ArenaGen.centre(m);
            for (Entity e : c.level.getEntitiesOfClass(com.bromax.exofall.entity.boss.ExofallBoss.class, new AABB(ac).inflate(30))) e.discard();
            Vec3 boss = Vec3.atBottomCenterOf(ac);
            Vec3 eye = boss.add(5.8, 2.4, 3.6);
            actor(c, ModEntities.RED_MARSHAL.get(), boss.x, boss.z, ac.getY() + 2, eye, 0);
            return new Camera(eye, boss.add(0, 1.8, 0));
        }, 120, 0, null));
        // tamed pets in bug armour
        shots.add(new Shot("pets_bug_armour", c -> {
            MeteorPiece m = c.meteors.get(MeteorStyle.RAINFOREST);
            Camera cam = clearView(c, m, 110);
            Object[][] pets = {{ModEntities.SHIELDBACK.get(), ArmorSet.ANCIENTSTONE, 4.6, -1.9, 0f}, {ModEntities.BLOOMMANTIS.get(), ArmorSet.REINFORCED_CARAPACE, 5.2, 1.4, 0f},
                    {ModEntities.COMBWASP.get(), ArmorSet.CRYSTALLIZED_HONEY, 3.8, 2.6, 1.6f}, {ModEntities.GLASSWING.get(), ArmorSet.MIREWEAVE, 6.4, -0.2, 2.6f},
                    {ModEntities.GATEHEAD.get(), ArmorSet.MARCHPLATE, 5.8, -4.2, 0f}};
            for (Object[] p : pets) {
                Vec3 at = ahead(cam, (double) p[2], (double) p[3]);
                Mob mob = actor(c, (EntityType<?>) p[0], at.x, at.z, (int) cam.eye().y, cam.eye(), (float) p[4]);
                Pets.tame(mob, (Pet) mob, c.player);
                mob.setItemSlot(EquipmentSlot.BODY, new ItemStack(((ArmorSet) p[1]).bugArmour.get()));
            }
            return cam;
        }, 160, 0, null));
        // the five armour sets and legendaries on stands
        shots.add(new Shot("gear", c -> {
            MeteorPiece m = c.meteors.get(MeteorStyle.DESERT);
            Camera cam = clearView(c, m, 200);
            Vec3 eye = cam.eye();
            ArmorSet[] sets = ArmorSet.values();
            var weapons = List.of(ModItems.GLASSWING_SCYTHE.get(), ModItems.ROYAL_GRANDHAMMER.get(), ModItems.QUADBLADE_OF_THE_SANDS.get(), ModItems.SERRATED_LONGSWORD.get(), ModItems.TRAPJAW_PINCER.get());
            Vec3 mid = ahead(cam, 4.2, 0);
            int fy = floorAt(c.level, (int) Math.floor(mid.x), (int) Math.floor(mid.z), (int) eye.y);
            // a level Polished Chitinstone pad from under the camera to behind the stands, air above it
            for (double dx = -6; dx <= 6; dx += 0.5) for (double dz = -6; dz <= 3; dz += 0.5) {   // half steps: no holes when the camera is diagonal
                BlockPos p = BlockPos.containing(ahead(cam, 4.2 + dz, dx)).atY(fy - 1);
                c.level.setBlockAndUpdate(p, com.bromax.exofall.registry.ModBlocks.POLISHED_CHITINSTONE.get().defaultBlockState());
                for (int up = 1; up <= 10; up++) c.level.setBlock(p.above(up), Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            for (int i = 0; i < sets.length; i++) {
                Vec3 at = ahead(cam, 4.6, -3.2 + i * 1.6);
                ArmorStand st = EntityType.ARMOR_STAND.create(c.level);
                st.moveTo(at.x, fy, at.z, 0, 0);
                Vec3 d = eye.subtract(st.position());
                st.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                st.setYBodyRot(st.getYRot());
                st.setShowArms(true);
                st.setNoBasePlate(true);
                st.addTag(TAG);
                for (ArmorItem.Type t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS})
                    st.setItemSlot(t.getSlot(), new ItemStack(sets[i].pieces.get(t).get()));
                st.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapons.get(i)));
                c.level.addFreshEntity(st);
            }
            Vec3 back = ahead(cam, -0.8, 0);
            return new Camera(new Vec3(back.x, fy + 2.0, back.z), new Vec3(mid.x, fy + 1.0, mid.z));
        }, 160, 0, null));
        // a Warrens room with its bugs
        shots.add(new Shot("warrens", c -> {
            MeteorPiece m = c.meteors.get(MeteorStyle.HIVE);
            m.initNoise();
            Dungeon dg = Dungeon.of(m);
            Dungeon.Room room = dg.rooms.stream().max(java.util.Comparator.comparingInt(r -> r.hx * r.hz)).orElseThrow();
            Vec3 eye = new Vec3(room.cx - room.hx + 1.5, room.floor + 2.4, room.cz - room.hz + 1.5);
            Vec3 at = new Vec3(room.cx + room.hx * 0.5, room.floor + 1.0, room.cz + room.hz * 0.5);
            Camera cam = new Camera(eye, at);
            actor(c, ModEntities.PROPOLIS_SPITTER.get(), room.cx + 1.5, room.cz + 0.5, room.floor + 3, eye, 1.5f);
            actor(c, ModEntities.HONEYGUARD.get(), room.cx - 0.5, room.cz - 1.0, room.floor + 3, eye, 0);
            actor(c, ModEntities.WAXMITE.get(), room.cx - 2.0, room.cz + 1.5, room.floor + 3, eye, 0);
            actor(c, ModEntities.WAXMITE.get(), room.cx - 1.2, room.cz + 2.3, room.floor + 3, eye, 0);
            return cam;
        }, 160, 0, null));
        // logo clip: the Apex Mantis on a lit magenta backdrop (keyed out later), one full idle cycle with attacks
        shots.add(new Shot("logo_mantis", c -> {
            BlockPos base = c.level.getSharedSpawnPos().atY(286);
            int R = 9, H = 12;
            for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -1; y <= H; y++) {
                boolean wall = Math.abs(x) == R || Math.abs(z) == R || y == -1 || y == H;
                c.level.setBlock(base.offset(x, y, z), wall ? Blocks.MAGENTA_CONCRETE.defaultBlockState()
                        : Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 15), 2);
            }
            Vec3 boss = Vec3.atBottomCenterOf(base);
            Vec3 eye = boss.add(3.9, 2.7, 3.9);
            Mob mantis = actor(c, ModEntities.APEX_MANTIS.get(), boss.x, boss.z, base.getY() + 1, eye, 0);
            return new Camera(eye, boss.add(0, 2.0, 0));
        }, 100, 165, c -> {
            if (c.actors.isEmpty()) return;
            if (c.clipTick == 20) trigger(c.actors.getFirst(), "combo");
            if (c.clipTick == 95) trigger(c.actors.getFirst(), "guard");
            if (c.clipTick == 128) trigger(c.actors.getFirst(), "riposte");
        }));
    }

    /**
     * Inside a meteor: tries 12 spots around the arena (two distances) and five look directions at each (toward the
     * dome, and up to 50 degrees off it), keeps the one with the longest clear line of sight, so the camera never
     * stares at a comb sheet, a hut wall or a tree trunk.
     */
    static Camera clearView(ServerContext c, MeteorPiece m, double baseAngle) {
        BlockPos ce = m.centre();
        Camera best = null;
        double bestScore = -1;
        for (double frac : new double[]{0.5, 0.62}) for (int ai = 0; ai < 12; ai++) {
            double a = Math.toRadians(baseAngle + ai * 30);
            double x = ce.getX() + Math.cos(a) * m.radius() * frac, z = ce.getZ() + Math.sin(a) * m.radius() * frac;
            int fy = floorAt(c.level, (int) Math.floor(x), (int) Math.floor(z), m.baseFloor() + 14);
            if (fy > m.baseFloor() + 10) continue;   // on top of something (a tree, a hut)
            Vec3 eye = new Vec3(x, fy + 2.4, z);
            BlockPos eb = BlockPos.containing(eye);
            if (!c.level.getBlockState(eb).getCollisionShape(c.level, eb).isEmpty()) continue;
            Vec3 toC = new Vec3(ce.getX() - x, 0, ce.getZ() - z).normalize();
            for (int di = -2; di <= 2; di++) {
                Vec3 dir = toC.yRot((float) Math.toRadians(di * 25));
                Vec3 end = eye.add(dir.scale(30)).add(0, -1.2, 0);
                var hit = c.level.clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, c.player));
                double clear = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 30 : hit.getLocation().distanceTo(eye);
                // the ground must be there for the cast: floor within 3 of ours 4-8 blocks out
                Vec3 mid = eye.add(dir.scale(6));
                int mf = floorAt(c.level, (int) Math.floor(mid.x), (int) Math.floor(mid.z), (int) eye.y + 2);
                double score = clear - Math.abs(di) * 1.5 - (Math.abs(mf - fy) > 3 ? 10 : 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = new Camera(eye, eye.add(dir.scale(20)).add(0, -2.2, 0));
                }
            }
        }
        Exofall.LOGGER.info("[showcase] clear view score {}", bestScore);
        return best != null ? best : interiorCamera(c, m, 0.62, baseAngle);
    }

    /** Inside a meteor, between the shell and the arena plaza, looking toward the arena dome. */
    static Camera interiorCamera(ServerContext c, MeteorPiece m, double frac, double angleDeg) {
        BlockPos ce = m.centre();
        double a = Math.toRadians(angleDeg + 20);
        double x = ce.getX() + Math.cos(a) * m.radius() * frac, z = ce.getZ() + Math.sin(a) * m.radius() * frac;
        int fy = floorAt(c.level, (int) Math.floor(x), (int) Math.floor(z), m.baseFloor() + 14);
        Vec3 eye = new Vec3(x, fy + 3.2, z);
        return new Camera(eye, new Vec3(ce.getX(), fy + 2.0, ce.getZ()));
    }

    private Showcase() {}
}
