package com.example.battlemobs;

import java.util.ArrayDeque;
import java.util.Iterator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** slither.io snake: orbits prey, damages whatever its body encircles, grows on kills, shrinks when hurt. */
public class SlitherMob extends BMob {
    static final EntityDataAccessor<Integer> LEN = SynchedEntityData.defineId(SlitherMob.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SlitherMob.class, EntityDataSerializers.INT);
    public static final double GAP = 0.4;
    public final ArrayDeque<Vec3> trail = new ArrayDeque<>();
    double heading; boolean init;

    public SlitherMob(EntityType<? extends SlitherMob> t, Level l) { super(t, l); }
    public static AttributeSupplier.Builder attrs() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.3); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(LEN, 40); entityData.define(COLOR, 0x44DD44); }
    public int len() { return entityData.get(LEN); }
    public int color() { return entityData.get(COLOR); }
    public void setColor(int c) { entityData.set(COLOR, c); }
    public float bodyR() { return (float) Math.min(1.4, 0.25 + len() * 0.003); }
    @Override public EntityDimensions getDimensions(Pose p) { float w = bodyR() * 2; return EntityDimensions.scalable(w, w); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> a) { if (a == LEN) refreshDimensions(); super.onSyncedDataUpdated(a); }
    @Override public boolean friendly(Entity o) { return false; }

    public void setLen(int l) {
        l = Mth_clamp(l, 15, 400); entityData.set(LEN, l);
        float max = 12 + l * 0.35f; getAttribute(Attributes.MAX_HEALTH).setBaseValue(max); setHealth(Math.min(getHealth(), max));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(2 + l * 0.04);
    }
    static int Mth_clamp(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
    @Override public boolean hurt(DamageSource s, float a) { boolean r = super.hurt(s, a); if (r && !level().isClientSide) setLen(len() - (int) Math.ceil(a * 1.5)); return r; }
    @Override public void onKill(LivingEntity v) { int g = (int) Math.min(80, v.getMaxHealth() * 0.8 + v.getBbWidth() * 3); float o = getMaxHealth(); setLen(len() + g); heal(getMaxHealth() - o); }

    @Override public void tick() {
        super.tick();
        Vec3 last = trail.peekFirst();
        if (last == null || last.distanceToSqr(position()) >= GAP * GAP) trail.addFirst(position());
        while (trail.size() > len()) trail.removeLast();
        if (level().isClientSide) return;
        if (!init) { init = true; heading = random.nextDouble() * 6.28; }
        double sp = getAttributeValue(Attributes.MOVEMENT_SPEED);
        LivingEntity t = tickCount % 10 == 0 || getTarget() == null || !getTarget().isAlive() ? nearest(28) : getTarget();
        setTarget(t);
        double want = heading;
        if (t != null) {
            Vec3 d = t.position().subtract(position()); double dist = Math.hypot(d.x, d.z);
            double R = Math.min(12, Math.max(Math.max(2.2, len() * 0.05), t.getBbWidth() / 2 + 1.5));
            double rad = Math.atan2(d.z, d.x);                    // toward target
            double tang = rad + Math.PI / 2, inward = Math.max(-1, Math.min(1, (dist - R) * 0.6));
            want = Math.atan2(Math.sin(tang) + Math.sin(rad) * inward, Math.cos(tang) + Math.cos(rad) * inward);
            if (tickCount % 10 == 5 && encircled(t, R)) {
                hit(t, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8f);
                t.setDeltaMovement(t.getDeltaMovement().add(d.multiply(1, 0, 1).normalize().scale(0.15)));
            }
        } else if (random.nextInt(30) == 0) want += (random.nextDouble() - .5) * 2;
        double diff = Math.atan2(Math.sin(want - heading), Math.cos(want - heading));
        heading += Math.max(-0.25, Math.min(0.25, diff));
        steer(new Vec3(Math.cos(heading), 0, Math.sin(heading)), sp);
        if (horizontalCollision) heading += Math.PI / 2;
    }

    /** True if the body path winds around e (total angle ~360deg) while staying close to it. */
    boolean encircled(LivingEntity e, double R) {
        double sum = 0, prev = Double.NaN; int n = 0; double lim = R + e.getBbWidth() + 3;
        for (Iterator<Vec3> it = trail.iterator(); it.hasNext() && n < 120; n++) {
            Vec3 p = it.next(); double dx = p.x - e.getX(), dz = p.z - e.getZ();
            if (dx * dx + dz * dz > lim * lim) return false;
            double a = Math.atan2(dz, dx);
            if (!Double.isNaN(prev)) sum += Math.atan2(Math.sin(a - prev), Math.cos(a - prev));
            prev = a;
        }
        return Math.abs(sum) > 5.6;
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("l", len()); t.putInt("c", color()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); setLen(t.getInt("l") == 0 ? 40 : t.getInt("l")); setColor(t.getInt("c")); }
}
