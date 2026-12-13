package com.example.battlemobs;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** agar.io cell: engulfs smaller mobs, grows on kills, splits, ejects mass to feed its group. */
public class AgarCell extends BMob {
    static final EntityDataAccessor<Float> MASS = SynchedEntityData.defineId(AgarCell.class, EntityDataSerializers.FLOAT);
    static final EntityDataAccessor<Integer> GROUP = SynchedEntityData.defineId(AgarCell.class, EntityDataSerializers.INT);
    static final float MIN = 6;
    int launch, splitCd, ejectCd, retarget;

    public AgarCell(EntityType<? extends AgarCell> t, Level l) { super(t, l); }
    public static AttributeSupplier.Builder attrs() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.MOVEMENT_SPEED, 0.3); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(MASS, 10f); entityData.define(GROUP, 0); }
    public static int colorOf(int g) { return java.awt.Color.HSBtoRGB((g & 0xFFFF) / 65535f, 0.65f, 0.95f) & 0xFFFFFF; }
    public int color() { return colorOf(group()); }
    public float mass() { return entityData.get(MASS); }
    public int group() { return entityData.get(GROUP); }
    public void setGroup(int g) { entityData.set(GROUP, g); }
    @Override public void onAddedToWorld() { super.onAddedToWorld(); if (group() == 0) setGroup(random.nextInt() | 1); }
    @Override public EntityDimensions getDimensions(Pose p) { float w = (float) Math.min(14, 0.5 + 0.16 * Math.sqrt(mass()) * 2); return EntityDimensions.scalable(w, w); }
    @Override public float maxUpStep() { return Math.max(0.6f, getBbWidth() * .5f); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> a) { if (a == MASS) refreshDimensions(); super.onSyncedDataUpdated(a); }
    @Override public boolean friendly(Entity o) { return o instanceof AgarCell c && c.group() == group(); }

    public void setMass(float m) {
        m = Math.max(MIN, m); entityData.set(MASS, m);
        float hp = getHealth(), max = 10 + m * 0.8f;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(max);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1 + m * 0.12);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Math.max(0.12, 0.32 * Math.pow(m / 10, -0.15)));
        setHealth(Math.min(hp, max));
    }
    public void gain(float m) { float o = getMaxHealth(); setMass(mass() + m); heal(getMaxHealth() - o); }

    @Override public boolean hurt(DamageSource s, float a) {
        boolean r = super.hurt(s, a);
        if (r && !level().isClientSide) setMass(mass() - a * 1.2f);
        return r;
    }
    @Override public void onKill(LivingEntity v) { gain(Math.min(400, v.getMaxHealth() * 0.5f + v.getBbWidth() * v.getBbHeight() * 3)); }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (launch > 0) { launch--; return; }
        if (splitCd > 0) splitCd--; if (ejectCd > 0) ejectCd--;
        float w = getBbWidth(), r = w / 2;
        // engulf everything smaller
        if (tickCount % 10 == 0) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox(), this::willAttack))
            if (e.getBbWidth() < w * 0.9 && Math.hypot(e.getX() - getX(), e.getZ() - getZ()) <= r * 0.8) {
                hit(e, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6f);
                Vec3 p = position().subtract(e.position()).multiply(1, 0, 1).scale(0.25); e.setDeltaMovement(e.getDeltaMovement().add(p));
            }
        // merge with own group after a while
        if (tickCount % 20 == 0 && tickCount > 400) for (AgarCell c : level().getEntitiesOfClass(AgarCell.class, getBoundingBox(), c -> c != this && c.group() == group() && c.tickCount > 400))
            if (c.mass() <= mass() && distanceTo(c) < r) { gain(c.mass()); c.discard(); }
        // choose target: smaller enemy; threat: bigger enemy
        LivingEntity prey = null, threat = null; double pd = 1e9, td = 1e9;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24), this::willAttack)) {
            double d = distanceToSqr(e);
            if (e.getBbWidth() < w * 0.9) { if (d < pd) { pd = d; prey = e; } }
            else if (e.getBbWidth() > w * 1.15 && d < 144 && d < td) { td = d; threat = e; }
        }
        setTarget(prey);
        double sp = getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (threat != null) {
            Vec3 away = position().subtract(threat.position());
            steer(away, sp);
            if (mass() > 24 && splitCd == 0 && groupSize() < 8) split(away, true);
        } else if (prey != null) {
            Vec3 d = prey.position().subtract(position()); double dist = Math.hypot(d.x, d.z);
            steer(d, sp);
            if (dist > r * 1.5 && dist < r * 2 + 10 && mass() > 24 && splitCd == 0 && groupSize() < 8 && prey.getBbWidth() < Math.sqrt(0.5) * w * 0.95) split(d, false);
        } else feedLeader(sp);
    }

    int groupSize() { return level().getEntitiesOfClass(AgarCell.class, getBoundingBox().inflate(64), c -> c.group() == group()).size(); }

    /** Idle: small cells push mass toward the biggest group member. */
    void feedLeader(double sp) {
        List<AgarCell> g = level().getEntitiesOfClass(AgarCell.class, getBoundingBox().inflate(24), c -> c != this && c.group() == group());
        AgarCell big = g.stream().filter(c -> c.mass() > mass()).max((a, b) -> Float.compare(a.mass(), b.mass())).orElse(null);
        if (big == null) return;
        Vec3 d = big.position().subtract(position());
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI); setYRot(yaw); yBodyRot = yaw;
        if (mass() > 14 && ejectCd == 0 && distanceTo(big) > getBbWidth() / 2 + 0.5) eject(d); else if (distanceTo(big) > big.getBbWidth() * 1.2) steer(d, sp);
    }

    void eject(Vec3 dir) {
        ejectCd = 8; setMass(mass() - 2);
        Vec3 d = dir.multiply(1, 0, 1).normalize();
        AgarPellet p = new AgarPellet(BattleMobs.PELLET.get(), level()); p.setColor(group());
        p.setPos(getX() + d.x * (getBbWidth() / 2 + .3), getY() + .3, getZ() + d.z * (getBbWidth() / 2 + .3));
        p.setDeltaMovement(d.scale(0.9)); level().addFreshEntity(p);
    }

    void split(Vec3 dir, boolean fleeing) {
        splitCd = 160; float half = mass() / 2; setMass(half);
        Vec3 d = dir.multiply(1, 0, 1).normalize();
        AgarCell c = new AgarCell(BattleMobs.AGAR.get(), level()); c.setGroup(group()); c.setMass(half); c.setHealth(Math.min(getHealth(), c.getMaxHealth()));
        c.setPos(getX() + d.x * getBbWidth() * .6, getY(), getZ() + d.z * getBbWidth() * .6);
        c.setDeltaMovement(d.x * 1.3, 0.1, d.z * 1.3); c.launch = 12; c.tickCount = 0;
        level().addFreshEntity(c);
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putFloat("m", mass()); t.putInt("g", group()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(GROUP, t.getInt("g")); setMass(t.getFloat("m") == 0 ? 10 : t.getFloat("m")); }
}
