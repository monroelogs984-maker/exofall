package com.bromax.exofall.client.render;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.config.ExofallConfig;
import com.bromax.exofall.entity.mob.Bug;
import com.bromax.exofall.entity.mob.Hideable;
import com.bromax.exofall.item.BugArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.geo.render.built.GeoBone;
import software.bernie.geckolib3.geo.render.built.GeoCube;
import software.bernie.geckolib3.geo.render.built.GeoModel;
import software.bernie.geckolib3.geo.render.built.GeoQuad;
import software.bernie.geckolib3.geo.render.built.GeoVertex;
import software.bernie.geckolib3.renderers.geo.GeoEntityRenderer;
import software.bernie.geckolib3.renderers.geo.GeoLayerRenderer;

import javax.vecmath.Vector3f;
import javax.vecmath.Vector4f;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Generic bug renderer. translucent: drawn see-through (glass wings, wing covers, bubbles). glow: a second, full-bright
 * pass with textures/entity/&lt;model&gt;_glowmask.png. Tamed pets in bug armour get a third pass (see {@link #ARMOUR_BONES}).
 * Hideable mobs (burrowed Sanddivers) are not drawn at all, shadow included. Babies are drawn at half size.
 */
public class BugRenderer<T extends EntityLivingBase & IAnimatable> extends GeoEntityRenderer<T> {
    /**
     * Bug armour: every cube of the body bones is drawn again as a slightly bigger shell with the armour's tiling plate
     * texture (textures/entity/bug_armour/&lt;set&gt;.png, 32x32, one texel per model pixel). Legs, wings, antennae and
     * tails stay bare, so it works on all eight pet models without per-model textures.
     */
    static final Set<String> ARMOUR_BONES = new HashSet<>(Arrays.asList("body", "thorax", "head", "neck", "seg0", "seg1", "seg2", "seg3", "ab0", "ab1", "ab2"));
    private static final float INFLATE = 0.03f, TEX = 32f / 16f;

    private enum Pass { NORMAL, GLOW, ARMOUR }

    protected final ExoGeoModel<T> geo;
    private final boolean translucent;
    private final float shadow;
    private Pass pass = Pass.NORMAL;
    private GeoBone currentBone;

    public BugRenderer(RenderManager rm, String model, float shadow, boolean translucent, boolean glow) {
        this(rm, new ExoGeoModel<>(model), shadow, translucent, glow);
    }

    public BugRenderer(RenderManager rm, ExoGeoModel<T> model, float shadow, boolean translucent, boolean glow) {
        super(rm, model);
        this.geo = model;
        this.shadowSize = shadow;
        this.shadow = shadow;
        this.translucent = translucent;
        if (glow) addLayer(new Layer(this, Pass.GLOW));
        addLayer(new Layer(this, Pass.ARMOUR));
    }

    // ------------------------------------------------------------------ hooks for special mobs

    /** Show or hide bones for this frame (shields, carried boulders, nectar). */
    protected void prepareBones(GeoModel model, T entity) {}

    /** True: drawn upside-down, feet on the ceiling. */
    protected boolean flipped(T entity) {
        return false;
    }

    protected static void hide(GeoModel model, String bone, boolean hidden) {
        model.getBone(bone).ifPresent(b -> b.setHidden(hidden));
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof Hideable && ((Hideable) entity).isHidden()) {
            shadowSize = 0;
            return;
        }
        shadowSize = baby(entity) ? shadow * 0.5f : shadow;
        super.doRender(entity, x, y, z, yaw, partialTicks);
        renderName(entity, x, y, z);
    }

    @Override
    protected boolean canRenderName(T entity) {
        return entity.hasCustomName() && (entity.getAlwaysRenderNameTagForRender() || entity == renderManager.pointedEntity)
                && !entity.isInvisibleToPlayer(Minecraft.getMinecraft().player) && !entity.isBeingRidden();
    }

    static boolean baby(EntityLivingBase e) {
        return e.isChild() || e instanceof Bug && ((Bug) e).isBaby();
    }

    @Override
    protected void applyRotations(T entity, float age, float yaw, float partialTicks) {
        if (flipped(entity)) {
            // flip about Z; under the flip a Y turn runs backwards, so the yaw is negated to keep the heading
            GlStateManager.translate(0, entity.height, 0);
            GlStateManager.rotate(180, 0, 0, 1);
            super.applyRotations(entity, age, -yaw, partialTicks);
        } else {
            super.applyRotations(entity, age, yaw, partialTicks);
        }
        if (baby(entity)) GlStateManager.scale(0.5f, 0.5f, 0.5f);
    }

    @Override
    public void render(GeoModel model, T entity, float partialTicks, float red, float green, float blue, float alpha) {
        if (pass == Pass.NORMAL) prepareBones(model, entity);
        super.render(model, entity, partialTicks, red, green, blue, alpha);
    }

    @Override
    public void renderEarly(T entity, float ticks, float red, float green, float blue, float partialTicks) {
        if (pass == Pass.NORMAL && translucent) {
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        }
    }

    @Override
    public void renderAfter(T entity, float ticks, float red, float green, float blue, float partialTicks) {
        if (pass == Pass.NORMAL && translucent) GlStateManager.disableBlend();
    }

    @Override
    public void renderRecursively(BufferBuilder builder, GeoBone bone, float red, float green, float blue, float alpha) {
        GeoBone outer = currentBone;
        currentBone = bone;
        super.renderRecursively(builder, bone, red, green, blue, alpha);
        currentBone = outer;
    }

    @Override
    public void renderCube(BufferBuilder builder, GeoCube cube, float red, float green, float blue, float alpha) {
        if (pass != Pass.ARMOUR) {
            super.renderCube(builder, cube, red, green, blue, alpha);
            return;
        }
        if (currentBone == null || !ARMOUR_BONES.contains(currentBone.getName())) return;
        MATRIX_STACK.moveToPivot(cube);
        MATRIX_STACK.rotate(cube);
        MATRIX_STACK.moveBackFromPivot(cube);
        shell(builder, cube);
    }

    private void shell(BufferBuilder out, GeoCube cube) {
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, z0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE, z1 = -Float.MAX_VALUE;
        for (GeoQuad q : cube.quads) {
            if (q == null) continue;
            for (GeoVertex v : q.vertices) {
                x0 = Math.min(x0, v.position.x); y0 = Math.min(y0, v.position.y); z0 = Math.min(z0, v.position.z);
                x1 = Math.max(x1, v.position.x); y1 = Math.max(y1, v.position.y); z1 = Math.max(z1, v.position.z);
            }
        }
        if (x0 > x1 || Math.min(x1 - x0, Math.min(y1 - y0, z1 - z0)) < 0.04f) return;   // skip flat cubes (membranes, fins)
        x0 -= INFLATE; y0 -= INFLATE; z0 -= INFLATE; x1 += INFLATE; y1 += INFLATE; z1 += INFLATE;
        float w = (x1 - x0) / TEX, h = (y1 - y0) / TEX, d = (z1 - z0) / TEX;
        // +y (top), -y, +z, -z, +x, -x
        quad(out, 0, 1, 0, w, d, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(out, 0, -1, 0, w, d, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(out, 0, 0, 1, w, h, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(out, 0, 0, -1, w, h, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        quad(out, 1, 0, 0, d, h, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(out, -1, 0, 0, d, h, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    /** One face, corners counter-clockwise from the bottom-left; u runs 0..uMax, v uMax..0 (tiles past 1). */
    private static void quad(BufferBuilder out, float nx, float ny, float nz, float uMax, float vMax, float... c) {
        float[][] uv = {{0, vMax}, {uMax, vMax}, {uMax, 0}, {0, 0}};
        Vector3f n = new Vector3f(nx, ny, nz);
        MATRIX_STACK.getNormalMatrix().transform(n);
        for (int i = 0; i < 4; i++) {
            Vector4f p = new Vector4f(c[i * 3], c[i * 3 + 1], c[i * 3 + 2], 1);
            MATRIX_STACK.getModelMatrix().transform(p);
            out.pos(p.x, p.y, p.z).tex(uv[i][0], uv[i][1]).color(1f, 1f, 1f, 1f).normal(n.x, n.y, n.z).endVertex();
        }
    }

    /** Re-draws the posed model for the glow and armour passes. */
    private void extraPass(T entity, float partialTicks, Pass p) {
        GeoModel model = geo.getModel(geo.getModelLocation(entity));
        if (p == Pass.GLOW) {
            if (!(entity instanceof Hideable) || !((Hideable) entity).isHidden()) {
                Minecraft.getMinecraft().renderEngine.bindTexture(geo.glowmask);
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                GlStateManager.depthFunc(GL11.GL_LEQUAL);
                GlStateManager.disableLighting();
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
                pass = Pass.GLOW;
                try {
                    render(model, entity, partialTicks, 1, 1, 1, 1);
                } finally {
                    pass = Pass.NORMAL;
                    int light = entity.getBrightnessForRender();
                    OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
                    GlStateManager.enableLighting();
                    GlStateManager.disableBlend();
                }
            }
        } else if (p == Pass.ARMOUR && ExofallConfig.PET_ARMOUR && entity instanceof EntityLiving) {
            ItemStack chest = entity.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof BugArmorItem)) return;
            Minecraft.getMinecraft().renderEngine.bindTexture(armourTexture((BugArmorItem) chest.getItem()));
            pass = Pass.ARMOUR;
            try {
                render(model, entity, partialTicks, 1, 1, 1, 1);
            } finally {
                pass = Pass.NORMAL;
            }
        }
    }

    private static ResourceLocation armourTexture(BugArmorItem item) {
        return Exofall.id("textures/entity/bug_armour/" + item.set().id + ".png");
    }

    private final class Layer extends GeoLayerRenderer<T> {
        private final Pass p;

        Layer(BugRenderer<T> r, Pass p) {
            super(r);
            this.p = p;
        }

        @Override
        public void render(T entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                           float netHeadYaw, float headPitch, software.bernie.geckolib3.core.util.Color color) {
            extraPass(entity, partialTicks, p);
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
