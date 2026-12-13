package com.example.battlemobs;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ball that never stops moving and bounces off blocks/mobs; weapons follow Weapon Ball Battles. */
public class WeaponBall extends BMob {
    public enum W {
        SWORD(2.4f, 4, 12, 0, .27f, 0xC8D0D8), DAGGER(1.7f, 2, 5, 0, .33f, 0xE0E0E0), STAFF(0, 3, 30, 16, .25f, 0x9B59FF),
        BOW(0, 4, 22, 22, .26f, 0xB5651D), SPEAR(3.2f, 5, 20, 0, .27f, 0xD8C080), SHIELD(1.7f, 3, 15, 0, .24f, 0x4A90E2),
        UNARMED(1.5f, 3, 8, 0, .34f, 0xF2C894), SCYTHE(2.7f, 5, 18, 0, .27f, 0x7A2E8E), SCEPTER(0, 6, 40, 16, .24f, 0xFFD700),
        SHURIKEN(0, 2, 28, 16, .3f, 0x555566), WRENCH(1.9f, 3, 14, 0, .26f, 0xE67E22), HAMMER(2.2f, 9, 40, 0, .2f, 0x8B8B8B),
        KATANA(2.5f, 4, 8, 0, .29f, 0xF5F5FF), FLASK(0, 2, 40, 13, .26f, 0x33CC66), LANCE(3.8f, 6, 25, 0, .27f, 0xFFFFFF),
        GRIMOIRE(0, 4, 35, 14, .24f, 0xAA2255);
        public final float reach, dmg, spd; public final int cd, range, color;
        W(float r, float d, int c, int rg, float s, int col) { reach = r; dmg = d; cd = c; range = rg; spd = s; color = col; }
    }
    static final EntityDataAccessor<Integer> WEAPON = SynchedEntityData.defineId(WeaponBall.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Boolean> FFA = SynchedEntityData.defineId(WeaponBall.class, EntityDataSerializers.BOOLEAN);
    double dx, dz; int cdT, bounceCd, combo, comboT; float power;

    public WeaponBall(EntityType<? extends WeaponBall> t, Level l) { super(t, l); }
    public static AttributeSupplier.Builder attrs() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.25); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(WEAPON, 0); entityData.define(FFA, true); }
    public W weapon() { return W.values()[entityData.get(WEAPON)]; }
    public boolean ffa() { return entityData.get(FFA); }
    public void setup(W w, boolean ffa) { entityData.set(WEAPON, w.ordinal()); entityData.set(FFA, ffa); }
    /** ffa=false version leaves other weapon balls alone. */
    @Override public boolean friendly(Entity o) { return !ffa() && o instanceof WeaponBall; }

    @Override public boolean hurt(DamageSource s, float a) { return super.hurt(s, weapon() == W.SHIELD ? a * 0.4f : a); }

    @Override public void tick() {
        if (!level().isClientSide) {
            if (dx == 0 && dz == 0) { double a = random.nextDouble() * Math.PI * 2; dx = Math.cos(a); dz = Math.sin(a); }
            double sp = weapon().spd;
            setDeltaMovement(dx * sp, getDeltaMovement().y, dz * sp);
            Vec3 before = position();
            super.tick();
            Vec3 m = position().subtract(before);
            if (horizontalCollision) { if (Math.abs(m.x) < sp * .5) dx = -dx; if (Math.abs(m.z) < sp * .5) dz = -dz; }
            if (bounceCd > 0) bounceCd--;
            else for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.15), x -> x != this && !(x instanceof ArmorStand))) {
                Vec3 d = position().subtract(e.position()); double l = Math.hypot(d.x, d.z);
                if (l > 1e-3) { dx = d.x / l; dz = d.z / l; bounceCd = 6; break; }
            }
            float yaw = (float) (Math.atan2(-dx, dz) * 180 / Math.PI); setYRot(yaw); yBodyRot = yaw;
            if (comboT > 0 && --comboT == 0) combo = 0;
            if (cdT > 0) cdT--; else attack();
        } else super.tick();
    }

    void attack() {
        W w = weapon();
        if (w.range == 0) {
            boolean any = false;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(w.reach), this::willAttack)) {
                if (Math.hypot(e.getX() - getX(), e.getZ() - getZ()) > w.reach + e.getBbWidth() / 2) continue;
                float d = w.dmg + power + (w == W.KATANA || w == W.DAGGER ? combo * 0.3f : 0);
                hit(e, d); any = true;
                Vec3 k = e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(w == W.HAMMER ? 1.3 : w == W.UNARMED ? .8 : .4);
                e.setDeltaMovement(e.getDeltaMovement().add(k.x, w == W.HAMMER ? .5 : .2, k.z));
                if (w == W.HAMMER) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                if (w == W.SCYTHE) heal(d * .3f);
                if (w == W.WRENCH) heal(2);
                if (w == W.SWORD) power = Math.min(power + .2f, 4);
            }
            if (any) { cdT = Math.max(2, w.cd - Math.min(combo, 6)); combo++; comboT = 60; } else cdT = 3;
            return;
        }
        LivingEntity t = nearest(w.range);
        if (t == null || !hasLineOfSight(t)) { cdT = 5; return; }
        cdT = w.cd; Vec3 dir = t.getEyePosition().subtract(position().add(0, .5, 0)).normalize();
        switch (w) {
            case GRIMOIRE -> {
                int s = random.nextInt(3); hit(t, w.dmg * (s == 2 ? 1.5f : 1));
                if (s == 0) t.setSecondsOnFire(5); else if (s == 1) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                if (level() instanceof ServerLevel sl) sl.sendParticles(s == 0 ? ParticleTypes.FLAME : s == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK, t.getX(), t.getY() + 1, t.getZ(), 25, .4, .6, .4, .05);
            }
            case SHURIKEN -> { for (int i = -1; i <= 1; i++) shoot(BProj.SHURIKEN, rot(dir, i * .2), 1.1f, w.dmg, 0.35f); }
            case BOW -> shoot(BProj.ARROW, dir, 1.7f, w.dmg, .3f);
            case FLASK -> { BProj p = shoot(BProj.POTION, dir.add(0, .25, 0).normalize(), .8f, w.dmg, .35f); }
            case SCEPTER -> { BProj p = shoot(BProj.SWARM, dir, .6f, w.dmg, .5f); if (p != null) { p.life = 80; p.heal = 1; } }
            default -> shoot(BProj.ORB, dir, .75f, w.dmg, .4f);
        }
    }
    static Vec3 rot(Vec3 v, double a) { return new Vec3(v.x * Math.cos(a) - v.z * Math.sin(a), v.y, v.x * Math.sin(a) + v.z * Math.cos(a)); }
    BProj shoot(int kind, Vec3 dir, float speed, float dmg, float size) {
        BProj p = new BProj(BattleMobs.PROJ.get(), level()).init(kind, weapon().color, size);
        p.setOwner(this); p.dmg = dmg; p.speed = speed; p.life = 40; p.setPos(getX(), getY() + .5, getZ());
        p.setDeltaMovement(dir.scale(speed)); level().addFreshEntity(p); return p;
    }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("w", entityData.get(WEAPON)); t.putBoolean("ffa", ffa()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(WEAPON, t.getInt("w")); entityData.set(FFA, t.getBoolean("ffa")); }
}
