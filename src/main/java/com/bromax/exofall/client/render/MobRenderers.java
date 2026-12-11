package com.bromax.exofall.client.render;

import com.bromax.exofall.entity.ExoThrowable;
import com.bromax.exofall.entity.boss.*;
import com.bromax.exofall.entity.mob.*;
import com.bromax.exofall.entity.mob.colony.*;
import com.bromax.exofall.entity.mob.desert.*;
import com.bromax.exofall.entity.mob.hive.*;
import com.bromax.exofall.entity.mob.rainforest.*;
import com.bromax.exofall.entity.mob.swamp.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.core.processor.IBone;
import software.bernie.geckolib3.geo.render.built.GeoModel;
import software.bernie.geckolib3.renderers.geo.GeoProjectilesRenderer;

import javax.annotation.Nullable;

/** GeckoLib renderers for Exofall mobs. Models/animations/textures come from tools/mobs/gen_mobs.py. */
public final class MobRenderers {
    private MobRenderers() {}

    public static void register() {
        reg(Mudgrub.class, rm -> new BugRenderer<>(rm, "mudgrub", 0.6f, false, false));
        reg(Glasswing.class, rm -> new BugRenderer<>(rm, "glasswing", 0.9f, true, false));
        reg(Bloodgnat.class, rm -> new BugRenderer<>(rm, "bloodgnat", 0.4f, true, false));
        bug(DivebellBeetle.class, "divebell_beetle", 0.6f, true, false);
        bug(Reedmantis.class, "reedmantis", 0.5f, true, false);
        bug(Combwasp.class, "combwasp", 0.4f, true, false);
        bug(Stinger.class, "stinger", 0.7f, true, false);
        bug(Nursemaid.class, "nursemaid", 0.5f, true, true);
        bug(Waxmite.class, "waxmite", 0.5f, false, false);
        bug(LarvaCocoon.class, "larva_cocoon", 0.45f, false, true);
        bug(Sanddiver.class, "sanddiver", 0.6f, false, false);
        bug(Shieldback.class, "shieldback", 0.9f, false, false);
        bug(EmberBeetle.class, "ember_beetle", 0.35f, false, true);
        reg(Roller.class, RollerRenderer::new);
        bug(GoldenScarab.class, "golden_scarab", 0.45f, false, true);
        bug(Twigwalker.class, "twigwalker", 0.6f, false, false);
        bug(Bloommantis.class, "bloommantis", 0.5f, true, false);
        bug(Leafcutter.class, "leafcutter", 0.4f, false, false);
        bug(LanternMoth.class, "lantern_moth", 0.3f, true, true);
        RenderingRegistry.registerEntityRenderingHandler(RolledBoulder.class, BoulderRenderer::new);
        bug(Bogspinner.class, "bogspinner", 0.7f, false, false);
        bug(MireLeech.class, "mire_leech", 0.3f, false, false);
        reg(Honeyguard.class, HoneyguardRenderer::new);
        bug(PropolisSpitter.class, "propolis_spitter", 0.5f, true, true);
        bug(Antlion.class, "antlion", 0.6f, false, false);
        bug(TombScorpion.class, "tomb_scorpion", 0.8f, false, true);
        reg(CanopyAssassin.class, AssassinRenderer::new);
        bug(Pouncer.class, "pouncer", 0.6f, false, true);
        RenderingRegistry.registerEntityRenderingHandler(SpitGlob.class, rm -> new GlobRenderer<>(rm, 1.2f));
        bug(TerrorOfTheBog.class, "terror_of_the_bog", 1.6f, false, true);
        bug(WaxenQueen.class, "waxen_queen", 1.4f, true, true);
        reg(DozenLeggedWrath.class, rm -> new BugRenderer<>(rm, new WrathModel(), 1.2f, false, true));
        bug(ApexMantis.class, "apex_mantis", 1.3f, true, true);
        bug(Scentrunner.class, "scentrunner", 0.4f, false, true);
        bug(Gatehead.class, "gatehead", 0.8f, false, false);
        bug(MortarMason.class, "mortar_mason", 0.6f, false, false);
        bug(Trapjaw.class, "trapjaw", 0.6f, false, false);
        bug(Burstling.class, "burstling", 0.4f, false, true);
        bug(RedMarshal.class, "red_marshal", 1.5f, false, true);
        reg(CaskAnt.class, CaskRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(BossGlob.class, rm -> new GlobRenderer<>(rm, 1.6f));
    }

    private static <T extends EntityLivingBase & IAnimatable> void reg(Class<T> cls, IRenderFactory<? super T> f) {
        RenderingRegistry.registerEntityRenderingHandler(cls, f);
    }

    private static <T extends EntityLivingBase & IAnimatable> void bug(Class<T> cls, String model, float shadow, boolean translucent, boolean glow) {
        RenderingRegistry.registerEntityRenderingHandler(cls, rm -> new BugRenderer<T>(rm, model, shadow, translucent, glow));
    }

    /** Honeyguard: its wax shield is only drawn while it still has one. */
    static final class HoneyguardRenderer extends BugRenderer<Honeyguard> {
        HoneyguardRenderer(RenderManager rm) {
            super(rm, "honeyguard", 1.0f, true, false);
        }

        @Override
        protected void prepareBones(GeoModel model, Honeyguard g) {
            hide(model, "shield", !g.hasShield());
        }
    }

    /** Canopy Assassin: drawn upside-down, feet on the ceiling, while it clings or climbs. */
    static final class AssassinRenderer extends BugRenderer<CanopyAssassin> {
        AssassinRenderer(RenderManager rm) {
            super(rm, "canopy_assassin", 0.6f, true, false);
        }

        @Override
        protected boolean flipped(CanopyAssassin a) {
            return a.state() == CanopyAssassin.CLINGING || a.state() == CanopyAssassin.CLIMBING;
        }
    }

    /** Cask Ant: drawn upside-down while it hangs; the belly's nectar is only drawn while it is full. */
    static final class CaskRenderer extends BugRenderer<CaskAnt> {
        CaskRenderer(RenderManager rm) {
            super(rm, "cask_ant", 0.5f, true, true);
        }

        @Override
        protected void prepareBones(GeoModel model, CaskAnt a) {
            hide(model, "nectar", !a.full());
        }

        @Override
        protected boolean flipped(CaskAnt a) {
            return a.hanging();
        }
    }

    /** Roller: the boulder it pushes is only drawn while it has one. */
    static final class RollerRenderer extends BugRenderer<Roller> {
        RollerRenderer(RenderManager rm) {
            super(rm, "roller", 0.7f, false, false);
        }

        @Override
        protected void prepareBones(GeoModel model, Roller r) {
            hide(model, "boulder", !r.hasBoulder());
        }
    }

    static final class BoulderRenderer extends GeoProjectilesRenderer<RolledBoulder> {
        BoulderRenderer(RenderManager rm) {
            super(rm, new ExoGeoModel<>("rolled_boulder"));
            this.shadowSize = 0.4f;
        }
    }

    /**
     * Dozen-legged Wrath: each trailing body segment turns by how much the heading changed between it and the
     * segment ahead, so the body follows the head's path (see DozenLeggedWrath#segmentYaw).
     */
    static final class WrathModel extends ExoGeoModel<DozenLeggedWrath> {
        WrathModel() {
            super("dozen_legged_wrath");
        }

        @Override
        public void setLivingAnimations(DozenLeggedWrath w, Integer id, @Nullable AnimationEvent event) {
            super.setLivingAnimations(w, id, event);
            float pt = event == null ? 0 : event.getPartialTick();
            for (int k = 1; k <= DozenLeggedWrath.SEGMENTS; k++) {
                float turn = MathHelper.wrapDegrees(w.segmentYaw(k - 1, pt) - w.segmentYaw(k, pt));
                IBone bone = getAnimationProcessor().getBone("seg" + k);
                if (bone != null) bone.setRotationY(bone.getRotationY() + turn * (float) (Math.PI / 180));
            }
        }
    }

    /** Spit and boss globs: their item (silk, propolis, mud, wax), drawn like a thrown snowball. */
    static final class GlobRenderer<T extends ExoThrowable> extends Render<T> {
        private final float scale;

        GlobRenderer(RenderManager rm, float scale) {
            super(rm);
            this.scale = scale;
        }

        @Override
        public void doRender(T e, double x, double y, double z, float yaw, float partialTicks) {
            GlStateManager.pushMatrix();
            GlStateManager.translate((float) x, (float) y, (float) z);
            GlStateManager.enableRescaleNormal();
            GlStateManager.scale(scale * 0.5f, scale * 0.5f, scale * 0.5f);
            GlStateManager.rotate(-renderManager.playerViewY, 0, 1, 0);
            GlStateManager.rotate((renderManager.options.thirdPersonView == 2 ? -1 : 1) * renderManager.playerViewX, 1, 0, 0);
            GlStateManager.rotate(180, 0, 1, 0);
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            Minecraft.getMinecraft().getRenderItem().renderItem(e.getItem(), ItemCameraTransforms.TransformType.GROUND);
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
            super.doRender(e, x, y, z, yaw, partialTicks);
        }

        @Override
        protected ResourceLocation getEntityTexture(T e) {
            return TextureMap.LOCATION_BLOCKS_TEXTURE;
        }
    }
}
