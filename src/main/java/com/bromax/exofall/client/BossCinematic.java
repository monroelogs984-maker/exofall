package com.bromax.exofall.client;

import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.entity.boss.ExofallBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.Collections;

/**
 * Boss intro cinematic (client). The view switches to a free camera that starts at the player's eyes,
 * swings round and pushes in on the boss's face while it roars, with letterbox bars and the boss's name and
 * subtitle. The player can't move or attack meanwhile (the server also makes them invulnerable), and the
 * HUD is hidden. Ends early if the boss disappears or the player dies.
 */
public final class BossCinematic {
    private static int bossId = -1, age, total;
    @Nullable private static Camera cam;
    private static Vec3d startEye = Vec3d.ZERO;
    private static float startYaw, startPitch;
    private static int savedView = -1;

    /** The view entity: never added to the world, only moved. Living, because 1.12's renderer expects one. */
    static final class Camera extends EntityLivingBase {
        Camera(World world) {
            super(world);
            setSize(0.1F, 0.1F);
        }

        @Override public float getEyeHeight() { return 0; }
        @Override public Iterable<ItemStack> getArmorInventoryList() { return Collections.emptyList(); }
        @Override public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) { return ItemStack.EMPTY; }
        @Override public void setItemStackToSlot(EntityEquipmentSlot slot, ItemStack stack) {}
        @Override public EnumHandSide getPrimaryHand() { return EnumHandSide.RIGHT; }

        void savePrev() {
            prevPosX = lastTickPosX = posX;
            prevPosY = lastTickPosY = posY;
            prevPosZ = lastTickPosZ = posZ;
            prevRotationYaw = rotationYaw;
            prevRotationPitch = rotationPitch;
            prevRotationYawHead = rotationYawHead;
            prevRenderYawOffset = renderYawOffset;
        }

        void place(double x, double y, double z, float yaw, float pitch) {
            setPosition(x, y, z);
            rotationYaw = rotationYawHead = renderYawOffset = yaw;
            rotationPitch = pitch;
        }
    }

    public static void start(int entityId, int ticks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || !ExofallConfig.BOSS_CINEMATIC) return;
        Entity boss = mc.world.getEntityByID(entityId);
        if (!(boss instanceof ExofallBoss)) return;
        stop();
        bossId = entityId;
        total = ticks;
        age = 0;
        startEye = mc.player.getPositionEyes(1);
        startYaw = mc.player.rotationYaw;
        startPitch = mc.player.rotationPitch;
        cam = new Camera(mc.world);
        cam.place(startEye.x, startEye.y, startEye.z, startYaw, startPitch);
        cam.savePrev();
        savedView = mc.gameSettings.thirdPersonView;
        mc.gameSettings.thirdPersonView = 0;
        mc.setRenderViewEntity(cam);
    }

    public static boolean active() {
        return cam != null;
    }

    private static void stop() {
        Minecraft mc = Minecraft.getMinecraft();
        if (cam != null && mc.player != null) mc.setRenderViewEntity(mc.player);
        if (savedView >= 0) mc.gameSettings.thirdPersonView = savedView;
        savedView = -1;
        cam = null;
        bossId = -1;
    }

    @Nullable
    private static ExofallBoss boss() {
        Minecraft mc = Minecraft.getMinecraft();
        Entity e = mc.world == null ? null : mc.world.getEntityByID(bossId);
        return e instanceof ExofallBoss ? (ExofallBoss) e : null;
    }

    private static double ease(double t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || cam == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        ExofallBoss b = boss();
        if (++age >= total || b == null || mc.player == null || !mc.player.isEntityAlive() || cam.world != mc.world) {
            stop();
            return;
        }
        cam.savePrev();
        double p = age / (double) total;
        // Boss face and front
        Vec3d face = b.getPositionVector().addVector(0, b.height * 0.6, 0);
        float bossYaw = b.rotationYaw;
        double dist = Math.max(4.5, b.width * 1.8 + 3.0);
        double height = b.height * 0.45 + 0.8;
        // Orbit from 50 degrees off the boss's right side to 15 degrees off its left while pushing in
        double orbit = Math.toRadians(bossYaw + lerp(ease((p - 0.1) / 0.75), 50, -15));
        double push = lerp(ease((p - 0.45) / 0.45), 1.0, 0.8);
        Vec3d shot = b.getPositionVector().addVector(-Math.sin(orbit) * dist * push, height, Math.cos(orbit) * dist * push);
        double e = ease(p / 0.35);
        Vec3d pos = new Vec3d(lerp(e, startEye.x, shot.x), lerp(e, startEye.y, shot.y), lerp(e, startEye.z, shot.z));
        // Don't put the camera inside a wall
        RayTraceResult hit = mc.world.rayTraceBlocks(face, pos, false, true, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) pos = hit.hitVec.add(face.subtract(hit.hitVec).normalize().scale(0.4));
        // Roar shake
        if (p > 0.45 && p < 0.75) {
            double amp = 0.06 * Math.sin((p - 0.45) / 0.3 * Math.PI);
            pos = pos.addVector((mc.world.rand.nextDouble() - 0.5) * amp, (mc.world.rand.nextDouble() - 0.5) * amp, 0);
        }
        Vec3d look = face.subtract(pos);
        float yaw = (float) (MathHelper.atan2(look.z, look.x) * (180 / Math.PI)) - 90f;
        float pitch = (float) -(MathHelper.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * (180 / Math.PI));
        float turn = (float) ease(p / 0.2);
        yaw = startYaw + MathHelper.wrapDegrees(yaw - startYaw) * turn;
        yaw = cam.prevRotationYaw + MathHelper.wrapDegrees(yaw - cam.prevRotationYaw);   // keep it continuous so it never spins the long way
        pitch = (float) lerp(turn, startPitch, pitch);
        cam.place(pos.x, pos.y, pos.z, yaw, pitch);
    }

    /** Hides the HUD and draws the letterbox, name and subtitle instead. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void overlay(RenderGameOverlayEvent.Pre event) {
        if (cam == null) return;
        event.setCanceled(true);
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        ExofallBoss b = boss();
        if (b == null) return;
        ScaledResolution res = event.getResolution();
        int w = res.getScaledWidth(), h = res.getScaledHeight();
        double p = (age + event.getPartialTicks()) / total;
        double bars = Math.min(ease(p / 0.12), ease((1 - p) / 0.1));
        int barH = (int) Math.round(h * 0.12 * bars);
        Gui.drawRect(0, 0, w, barH, 0xFF000000);
        Gui.drawRect(0, h - barH, w, h, 0xFF000000);
        double a = Math.min(ease((p - 0.4) / 0.12), ease((0.97 - p) / 0.1));
        int alpha = (int) (a * 255);
        if (alpha < 8) return;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        String name = b.getDisplayName().getFormattedText();
        String sub = b.subtitle().getFormattedText();
        GlStateManager.enableBlend();
        GlStateManager.pushMatrix();
        GlStateManager.translate(w / 2f, h * 0.68f, 0);
        GlStateManager.scale(3f, 3f, 1f);
        font.drawStringWithShadow(name, -font.getStringWidth(name) / 2f, 0, (alpha << 24) | 0xF2E2B0);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.translate(w / 2f, h * 0.68f + 32, 0);
        GlStateManager.scale(1.25f, 1.25f, 1f);
        font.drawStringWithShadow(sub, -font.getStringWidth(sub) / 2f, 0, (alpha << 24) | 0xB0A890);
        GlStateManager.popMatrix();
        GlStateManager.disableBlend();
    }

    @SubscribeEvent
    public static void freezeMovement(InputUpdateEvent event) {
        if (cam == null) return;
        event.getMovementInput().moveForward = 0;
        event.getMovementInput().moveStrafe = 0;
        event.getMovementInput().forwardKeyDown = event.getMovementInput().backKeyDown = false;
        event.getMovementInput().leftKeyDown = event.getMovementInput().rightKeyDown = false;
        event.getMovementInput().jump = false;
        event.getMovementInput().sneak = false;
    }

    @SubscribeEvent
    public static void hideHand(net.minecraftforge.client.event.RenderHandEvent event) {
        if (cam != null) event.setCanceled(true);
    }

    /** No attacking or using items while it plays. */
    @SubscribeEvent
    public static void blockClicks(MouseEvent event) {
        if (cam != null && event.getButton() >= 0) event.setCanceled(true);
    }

    private BossCinematic() {}
}
