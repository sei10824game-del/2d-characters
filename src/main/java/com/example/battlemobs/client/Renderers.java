package com.example.battlemobs.client;

import com.example.battlemobs.*;
import com.example.battlemobs.ArrasForms.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Iterator;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BattleMobs.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Renderers {
    static final ResourceLocation WHITE = new ResourceLocation(BattleMobs.ID, "textures/entity/white.png");

    @SubscribeEvent public static void reg(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(BattleMobs.SHOGI.get(), ShogiR::new); e.registerEntityRenderer(BattleMobs.BALL.get(), BallR::new);
        e.registerEntityRenderer(BattleMobs.AGAR.get(), AgarR::new); e.registerEntityRenderer(BattleMobs.PELLET.get(), PelletR::new);
        e.registerEntityRenderer(BattleMobs.SLITHER.get(), SlitherR::new); e.registerEntityRenderer(BattleMobs.ARRAS.get(), ArrasR::new);
        e.registerEntityRenderer(BattleMobs.PROJ.get(), ProjR::new);
    }

    abstract static class Base<T extends Entity> extends EntityRenderer<T> {
        Base(EntityRendererProvider.Context c) { super(c); }
        @Override public ResourceLocation getTextureLocation(T e) { return WHITE; }
        abstract void draw(T e, float pt, Prim p, MultiBufferSource buf);
        @Override public void render(T e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose(); draw(e, pt, new Prim(ps, buf.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light), buf); ps.popPose();
            super.render(e, yaw, pt, ps, buf, light);
        }
    }
    static float yaw(Entity e, float pt) { return Mth.rotLerp(pt, e.yRotO, e.getYRot()); }

    // ---------------- shogi
    static final class ShogiR extends Base<ShogiMob> {
        static final float[][] PENT = {{0, .5f}, {-.32f, .2f}, {-.4f, -.42f}, {.4f, -.42f}, {.32f, .2f}};
        ShogiR(EntityRendererProvider.Context c) { super(c); }
        @Override void draw(ShogiMob e, float pt, Prim p, MultiBufferSource buf) {
            boolean enemy = e.team() == 1;
            p.ps.mulPose(Axis.YP.rotationDegrees(-yaw(e, pt)));
            p.poly(enemy ? 0xB0763A : 0xE9C77F, PENT, 0.02f, 0.22f);
            p.ps.translate(0, 0.23, 0.02);
            p.ps.mulPose(Axis.XP.rotationDegrees(-90)); p.ps.mulPose(Axis.YP.rotationDegrees(180)); p.ps.scale(.06f, .06f, .06f);
            String k = enemy ? e.piece().kanjiEnemy : e.piece().kanji; Font f = Minecraft_font();
            boolean prom = e.piece().ordinal() >= ShogiMob.Piece.DRAGON.ordinal();
            f.drawInBatch(k, -f.width(k) / 2f, -4, prom ? 0xCC0000 : 0x1A0F00, false, p.ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, p.light);
        }
        Font Minecraft_font() { return getFont(); }
    }

    // ---------------- weapon ball
    static final class BallR extends Base<WeaponBall> {
        BallR(EntityRendererProvider.Context c) { super(c); }
        @Override void draw(WeaponBall e, float pt, Prim p, MultiBufferSource buf) {
            WeaponBall.W w = e.weapon(); int wc = w.color, dark = 0x444444;
            p.sphere(e.ffa() ? 0xE05555 : 0x5599E0, 0, .45f, 0, .45f, 8, 12);
            p.sphere(0xFFFFFF, .16f, .6f, .38f, .1f, 4, 6); p.sphere(0xFFFFFF, -.16f, .6f, .38f, .1f, 4, 6);
            p.ps.translate(0, .45, 0);
            float spin = w.range == 0 && w != WeaponBall.W.SHIELD && w != WeaponBall.W.UNARMED ? (e.tickCount + pt) * 14 : 0;
            p.ps.mulPose(Axis.YP.rotationDegrees(-yaw(e, pt) + spin));
            switch (w) {
                case SWORD -> { p.box(0x8B5A2B, -.04f, -.04f, .4f, .04f, .04f, .65f); p.box(0xCCCC44, -.2f, -.04f, .62f, .2f, .04f, .7f); p.box(wc, -.06f, -.03f, .7f, .06f, .03f, 2.2f); }
                case DAGGER -> { p.box(0x8B5A2B, -.03f, -.03f, .4f, .03f, .03f, .6f); p.box(wc, -.05f, -.02f, .6f, .05f, .02f, 1.4f); }
                case KATANA -> { p.box(0x222222, -.03f, -.03f, .4f, .03f, .03f, .75f); p.box(0xCCAA33, -.1f, -.03f, .75f, .1f, .03f, .8f); p.box(wc, -.04f, -.02f, .8f, .04f, .02f, 2.4f); }
                case SPEAR -> { p.box(0x8B5A2B, -.035f, -.035f, .4f, .035f, .035f, 2.6f); p.box(wc, -.1f, -.03f, 2.6f, .1f, .03f, 3.1f); }
                case LANCE -> { p.box(0xDDDDDD, -.05f, -.05f, .4f, .05f, .05f, 3.2f); p.box(0xCC2222, -.2f, -.2f, .9f, .2f, .2f, 1.4f); p.box(wc, -.12f, -.12f, 3.2f, .12f, .12f, 3.7f); }
                case HAMMER -> { p.box(0x8B5A2B, -.05f, -.05f, .4f, .05f, .05f, 1.9f); p.box(wc, -.3f, -.25f, 1.7f, .3f, .25f, 2.2f); }
                case SCYTHE -> { p.box(0x6B4A2B, -.04f, -.04f, .4f, .04f, .04f, 2.0f); p.box(wc, -.9f, -.04f, 1.8f, .06f, .06f, 2.0f); p.box(wc, -.9f, -.04f, 1.5f, -.75f, .06f, 2.0f); }
                case WRENCH -> { p.box(0xAAAAAA, -.05f, -.05f, .4f, .05f, .05f, 1.4f); p.box(wc, -.2f, -.06f, 1.35f, .2f, .06f, 1.65f); }
                case SHIELD -> { p.box(wc, -.4f, -.4f, .5f, .4f, .4f, .62f); p.box(0xFFFFFF, -.1f, -.1f, .62f, .1f, .1f, .66f); }
                case UNARMED -> { p.box(0x553311, -.3f, -.45f, .2f, -.05f, -.3f, .6f); p.box(0x553311, .05f, -.45f, .2f, .3f, -.3f, .6f); }
                case STAFF -> { p.box(0x6B4A2B, -.04f, -.04f, .4f, .04f, .04f, 1.8f); p.sphere(wc, 0, 0, 1.95f, .2f, 5, 8); }
                case SCEPTER -> { p.box(wc, -.04f, -.04f, .4f, .04f, .04f, 1.4f); p.sphere(0xFF5588, 0, 0, 1.55f, .25f, 5, 8); }
                case BOW -> { for (int i = -3; i < 3; i++) { float y = i * .17f, z = .6f + (float) Math.cos(i * .3) * .3f; p.box(wc, -.03f, y, z, .03f, y + .17f, z + .06f); } p.box(0xFFFFFF, -.01f, -.5f, .62f, .01f, .5f, .64f); }
                case SHURIKEN -> { p.box(wc, -.5f, -.02f, .6f, .5f, .02f, .7f); p.box(wc, -.05f, -.02f, .2f, .05f, .02f, 1.1f); }
                case FLASK -> { p.box(0xBBDDFF, -.04f, -.04f, .55f, .04f, .04f, .95f); p.sphere(wc, 0, 0, .55f, .22f, 5, 8); }
                case GRIMOIRE -> { p.box(0x7A1A3A, -.3f, -.04f, .5f, .3f, .04f, 1.1f); p.box(wc, -.26f, .04f, .54f, .26f, .06f, 1.06f); }
            }
        }
    }

    // ---------------- agar
    static final class AgarR extends Base<AgarCell> {
        AgarR(EntityRendererProvider.Context c) { super(c); }
        @Override void draw(AgarCell e, float pt, Prim p, MultiBufferSource buf) {
            float r = e.getBbWidth() / 2; int c = e.color();
            p.sphere(c, 0, r, 0, r, 10, 16);
            p.sphere(0xFFFFFF & (c | 0x606060), 0, r * 1.02f, 0, r * .9f, 6, 10);
        }
    }
    static final class PelletR extends Base<AgarPellet> {
        PelletR(EntityRendererProvider.Context c) { super(c); }
        @Override void draw(AgarPellet e, float pt, Prim p, MultiBufferSource buf) { p.sphere(e.color(), 0, .15f, 0, .15f, 5, 8); }
    }

    // ---------------- slither
    static final class SlitherR extends Base<SlitherMob> {
        SlitherR(EntityRendererProvider.Context c) { super(c); }
        @Override public boolean shouldRender(SlitherMob e, Frustum f, double x, double y, double z) { return true; }
        @Override void draw(SlitherMob e, float pt, Prim p, MultiBufferSource buf) {
            float R = e.bodyR(); int col = e.color(); Vec3 o = e.getPosition(pt);
            int step = Math.max(1, (int) (R / .3f)), i = 0, n = Math.max(1, e.len());
            for (Iterator<Vec3> it = e.trail.iterator(); it.hasNext(); i++) {
                Vec3 t = it.next(); if (i % step != 0 || i == 0) continue;
                float rr = R * (1 - .45f * i / n); int c = (i / step) % 3 == 0 ? (col | 0x303030) : col;
                p.sphere(c, (float) (t.x - o.x), (float) (t.y - o.y) + rr, (float) (t.z - o.z), rr, 4, 7);
            }
            p.sphere(col, 0, R, 0, R, 8, 12);
            p.ps.mulPose(Axis.YP.rotationDegrees(-yaw(e, pt)));
            for (int s = -1; s <= 1; s += 2) { p.sphere(0xFFFFFF, s * R * .5f, R * 1.3f, R * .6f, R * .3f, 4, 6); p.sphere(0x000000, s * R * .5f, R * 1.32f, R * .85f, R * .16f, 3, 5); }
        }
    }

    // ---------------- arras
    static final class ArrasR extends Base<ArrasMob> {
        ArrasR(EntityRendererProvider.Context c) { super(c); }
        static int dark(int c, float k) { return ((int) ((c >> 16 & 255) * k) << 16) | ((int) ((c >> 8 & 255) * k) << 8) | (int) ((c & 255) * k); }
        @Override void draw(ArrasMob e, float pt, Prim p, MultiBufferSource buf) {
            Form f = e.form(); float R = f.r * e.scale(); float y = yaw(e, pt);
            int col = f.color >= 0 ? f.color : ArrasForms.TEAM_COL[e.team()], oc = dark(col, .7f);
            p.ps.mulPose(Axis.YP.rotationDegrees(-y));
            float spin = (e.tickCount + pt) * (f.kind == Kind.SHAPE ? 3 : 14);
            float h = f.kind == Kind.SHAPE ? R * .9f : R;
            if (f.has("smash")) {
                p.ngon(0x333333, 6, R * 1.25f, .05f, h * .9f, f.has("spin") ? spin : e.tickCount * 6); p.ngon(0x555555, 6, R * 1.1f, .05f, h * 1.05f, f.has("spin") ? spin : e.tickCount * 6);
                p.ngon(oc, 14, R * .75f, .05f, h * 1.1f, 0); p.ngon(col, 14, R * .68f, .05f, h * 1.15f, 0);
            } else if (f.sides == 0) { p.sphere(oc, 0, R * .5f, 0, R * .5f, 6, 10); p.sphere(col, 0, R * .5f, 0, R * .46f, 6, 10); }
            else { float rot = f.kind == Kind.SHAPE ? spin : 0; p.ngon(oc, f.sides, R, 0, h, rot); p.ngon(col, f.sides, R * .88f, .01f, h * 1.04f, rot); }
            if (f.kind == Kind.SHAPE) return;
            if (f.sides == 0 || f.kind == Kind.TANK) { if (!f.has("smash")) { p.ngon(oc, 14, R, 0, R, 0); p.ngon(col, 14, R * .9f, .01f, R * 1.04f, 0); } }
            float gy = R * .5f;
            for (G g : f.guns) {
                p.ps.pushPose();
                if (g.auto) {
                    p.ps.translate(g.ox * R, 0, g.oz * R); p.ngon(0x777777, 10, R * .45f, 0, R * 1.2f, 0);
                    p.ps.mulPose(Axis.YP.rotationDegrees(-(Mth.rotLerp(pt, e.autoYaw(), e.autoYaw()) - y) - g.ang));
                } else p.ps.mulPose(Axis.YP.rotationDegrees(-g.ang));
                float w = g.wid * R * .5f, x = g.off * R, L = g.len * R, hh = g.auto ? R * 1.2f * .6f : gy;
                p.box(0x666666, x - w - .02f, hh - w - .02f, g.auto ? 0 : R * .2f, x + w + .02f, hh + w + .02f, L);
                p.box(0x9A9A9A, x - w, hh - w, g.auto ? 0 : R * .2f, x + w, hh + w, L + .01f);
                if (g.type == 2 || g.type == 1 || g.type == 3) p.box(0x9A9A9A, x - w * 1.5f, hh - w * 1.5f, L - R * .35f, x + w * 1.5f, hh + w * 1.5f, L + .01f);
                p.ps.popPose();
            }
        }
    }

    // ---------------- projectiles
    static final class ProjR extends Base<BProj> {
        ProjR(EntityRendererProvider.Context c) { super(c); }
        @Override void draw(BProj e, float pt, Prim p, MultiBufferSource buf) {
            float s = e.size(); int c = e.color(), dk = ArrasR.dark(c, .7f); Vec3 v = e.getDeltaMovement();
            float yaw = v.lengthSqr() > 1e-4 ? (float) (Math.atan2(-v.x, v.z) * 180 / Math.PI) : 0;
            p.ps.translate(0, s / 2, 0);
            switch (e.kind()) {
                case BProj.DRONE, BProj.MINION -> { p.ps.mulPose(Axis.YP.rotationDegrees(-yaw + 180)); p.ngon(dk, 3, s * .65f, -s * .3f, s * .3f, 0); p.ngon(c, 3, s * .5f, -s * .3f, s * .33f, 0); }
                case BProj.TRAP -> { float r = (e.tickCount + pt) * 2; p.ngon(dk, 3, s * .8f, -s * .3f, s * .3f, r); p.ngon(c, 3, s * .7f, -s * .3f, s * .33f, r + 60); p.ngon(c, 3, s * .7f, -s * .3f, s * .33f, r); }
                case BProj.ARROW -> { p.ps.mulPose(Axis.YP.rotationDegrees(-yaw)); p.box(0x8B5A2B, -.02f, -.02f, -.5f, .02f, .02f, .5f); p.box(c, -.05f, -.05f, .5f, .05f, .05f, .6f); }
                case BProj.SHURIKEN -> { p.ps.mulPose(Axis.YP.rotationDegrees((e.tickCount + pt) * 40)); p.box(c, -.25f, -.02f, -.04f, .25f, .02f, .04f); p.box(c, -.04f, -.02f, -.25f, .04f, .02f, .25f); }
                case BProj.POTION -> p.sphere(c, 0, 0, 0, s / 2, 5, 8);
                default -> { p.sphere(dk, 0, 0, 0, s / 2, 5, 8); p.sphere(c, 0, 0, 0, s * .43f, 5, 8); }
            }
        }
    }
}
