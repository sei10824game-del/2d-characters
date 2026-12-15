package com.example.battlemobs;

import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** Every projectile/drone/trap of the mod. */
public class BProj extends Projectile {
    public static final int BULLET = 0, DRONE = 1, TRAP = 2, MINION = 3, SWARM = 4, ORB = 5, ARROW = 6, SHURIKEN = 7, POTION = 8;
    static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BProj.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(BProj.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BProj.class, EntityDataSerializers.FLOAT);
    public float dmg = 2, speed = 1, kb = 0.3f, heal; public int pen = 1, life = 40, effect, age, hitCd;

    public BProj(EntityType<? extends BProj> t, Level l) { super(t, l); noPhysics = false; }
    @Override protected void defineSynchedData() { entityData.define(KIND, 0); entityData.define(COLOR, 0xFFFFFF); entityData.define(SIZE, 0.3f); }
    public int kind() { return entityData.get(KIND); }
    public int color() { return entityData.get(COLOR); }
    public float size() { return entityData.get(SIZE); }
    public BProj init(int kind, int color, float size) { entityData.set(KIND, kind); entityData.set(COLOR, color); entityData.set(SIZE, size); refreshDimensions(); return this; }
    @Override public EntityDimensions getDimensions(Pose p) { float s = size(); return EntityDimensions.scalable(s, s); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> a) { if (a == SIZE) refreshDimensions(); super.onSyncedDataUpdated(a); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isNoGravity() { return true; }

    @Override protected boolean canHitEntity(Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive()) return false;
        return getOwner() instanceof BMob b ? b.willAttack(le) : le != getOwner();
    }

    @Override public void tick() {
        super.tick(); age++;
        int k = kind(); boolean seeker = k == DRONE || k == MINION || k == SWARM;
        if (!level().isClientSide) {
            Entity o = getOwner();
            if (--life <= 0 || ((k == DRONE || k == MINION) && (o == null || !o.isAlive()))) { discard(); return; }
            if (seeker) home(o);
            if (k == TRAP) setDeltaMovement(getDeltaMovement().scale(0.88));
            if (k == POTION) setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
            if (k == MINION && age % 25 == 0 && o instanceof BMob b) {
                LivingEntity t = b.nearest(14);
                if (t != null) { BProj p = new BProj(BattleMobs.PROJ.get(), level()).init(BULLET, color(), 0.25f);
                    p.setOwner(o); p.dmg = dmg * .5f; p.life = 25; p.setPos(position());
                    p.setDeltaMovement(t.getEyePosition().subtract(position()).normalize().scale(1.1)); level().addFreshEntity(p); }
            }
            if (hitCd > 0) hitCd--;
            if (k == DRONE || k == MINION) {
                if (hitCd == 0) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3), this::canHitEntity)) { apply(e); hitCd = 8; break; }
            } else {
                HitResult hr = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hr.getType() != HitResult.Type.MISS) onHit(hr);
            }
        }
        if (!isRemoved()) { Vec3 v = getDeltaMovement(); setPos(getX() + v.x, getY() + v.y, getZ() + v.z); }
    }

    void home(Entity o) {
        LivingEntity t = null;
        if (o instanceof Mob m && m.getTarget() != null && canHitEntity(m.getTarget())) t = m.getTarget();
        else if (o instanceof BMob b || kind() == SWARM) {
            Vec3 c = o != null && kind() != SWARM ? o.position() : position();
            t = level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(kind() == SWARM ? 18 : 16), this::canHitEntity)
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
        }
        Vec3 want;
        if (t != null) want = t.position().add(0, t.getBbHeight() * .5, 0).subtract(position());
        else if (o != null) { double a = age * 0.08 + getId(); want = o.position().add(Math.cos(a) * 3, 1.2, Math.sin(a) * 3).subtract(position()); }
        else return;
        double l = want.length(); if (l < 1e-3) return;
        double turn = kind() == SWARM ? 0.35 : 0.2;
        setDeltaMovement(getDeltaMovement().scale(1 - turn).add(want.scale(speed / l * turn)));
    }

    @Override protected void onHit(HitResult r) {
        if (kind() == POTION) { splash(); discard(); return; }
        super.onHit(r);
    }
    @Override protected void onHitEntity(EntityHitResult r) { if (r.getEntity() instanceof LivingEntity e) apply(e); }
    @Override protected void onHitBlock(BlockHitResult r) {
        if (kind() == TRAP) { setDeltaMovement(Vec3.ZERO); return; }
        discard();
    }

    void apply(LivingEntity e) {
        Entity o = getOwner();
        DamageSource s = damageSources().mobProjectile(this, o instanceof LivingEntity l ? l : null);
        BMob.hit(e, s, dmg);
        Vec3 v = getDeltaMovement(); if (v.lengthSqr() > 1e-4) e.setDeltaMovement(e.getDeltaMovement().add(v.normalize().scale(kb)));
        if (heal > 0 && o instanceof LivingEntity l) l.heal(heal);
        if (kind() != DRONE && kind() != MINION && --pen <= 0) discard();
    }

    void splash() {
        MobEffectInstance[] fx = {new MobEffectInstance(MobEffects.POISON, 100, 1), new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2),
            new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), new MobEffectInstance(MobEffects.HARM, 1, 0)};
        MobEffectInstance m = fx[random.nextInt(fx.length)];
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.EFFECT, getX(), getY(), getZ(), 20, 1, .5, 1, .05);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.5), this::canHitEntity)) {
            BMob.hit(e, damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), dmg); e.addEffect(new MobEffectInstance(m));
        }
    }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
