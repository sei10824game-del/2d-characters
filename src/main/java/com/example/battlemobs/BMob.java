package com.example.battlemobs;

import java.util.Comparator;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Base of every mod mob: side logic, targeting, steering. */
public abstract class BMob extends PathfinderMob {
    protected BMob(EntityType<? extends BMob> t, Level l) { super(t, l); setPersistenceRequired(); }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected void registerGoals() {}

    /** true = same side, never attacked by this mob. */
    public abstract boolean friendly(Entity o);

    public boolean willAttack(LivingEntity e) {
        if (e == this || !e.isAlive() || e instanceof ArmorStand || friendly(e)) return false;
        return !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    public LivingEntity nearest(double r) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), this::willAttack)
            .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Damage that ignores i-frames so rapid hits all land. */
    public static boolean hit(LivingEntity v, DamageSource s, float a) { v.invulnerableTime = 0; return v.hurt(s, a); }
    public boolean hit(LivingEntity v, float a) { return hit(v, damageSources().mobAttack(this), a); }

    public void onKill(LivingEntity victim) {}

    @Override public boolean hurt(DamageSource s, float a) {
        if (s.getEntity() instanceof BMob b && b != this && friendly(b)) return false;
        return super.hurt(s, a);
    }

    @Override protected void doPush(Entity e) { if (!(e instanceof BMob b && friendly(b))) super.doPush(e); }

    /** Walk toward dir (horizontal) at speed blocks/tick, face it, hop obstacles. */
    protected void steer(Vec3 dir, double sp) {
        double l = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        if (l < 1e-4) return;
        Vec3 d = getDeltaMovement();
        double nx = dir.x / l * sp, nz = dir.z / l * sp;
        setDeltaMovement(d.x + (nx - d.x) * 0.5, d.y, d.z + (nz - d.z) * 0.5);
        float yaw = (float) (Math.atan2(-dir.x, dir.z) * 180 / Math.PI);
        setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
        if (horizontalCollision && onGround()) setDeltaMovement(getDeltaMovement().x, 0.5, getDeltaMovement().z);
    }
}
