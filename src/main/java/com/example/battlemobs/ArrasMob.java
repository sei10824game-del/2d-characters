package com.example.battlemobs;

import com.example.battlemobs.ArrasForms.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** arras.io tank / shape / crasher / sentry / boss. Levels up on kills, random stat each level, evolves by tier. */
public class ArrasMob extends BMob {
    static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ArrasMob.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> TEAM = SynchedEntityData.defineId(ArrasMob.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(ArrasMob.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> AUTO = SynchedEntityData.defineId(ArrasMob.class, EntityDataSerializers.FLOAT);
    static final int STATS = 8, STAT_MAX = 9;

    int xp, bodyCd, strafe = 1, wander; final int[] stat = new int[STATS]; float[] timer = new float[0]; final List<BProj> drones = new ArrayList<>();
    double heading;

    public ArrasMob(EntityType<? extends ArrasMob> t, Level l) { super(t, l); }
    public static AttributeSupplier.Builder attrs() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.2); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(FORM, 0); entityData.define(TEAM, 0); entityData.define(LEVEL, 1); entityData.define(AUTO, 0f); }
    public Form form() { return ArrasForms.ALL.get(entityData.get(FORM)); }
    public int team() { return entityData.get(TEAM); }
    public int lvl() { return entityData.get(LEVEL); }
    public float autoYaw() { return entityData.get(AUTO); }
    public float scale() { return 1 + lvl() * 0.012f; }
    @Override public EntityDimensions getDimensions(Pose p) { float w = form().r * 2 * scale(); return EntityDimensions.scalable(w, Math.max(.5f, w * .8f)); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> a) { if (a == FORM || a == LEVEL) refreshDimensions(); super.onSyncedDataUpdated(a); }
    @Override public boolean friendly(Entity o) { return o instanceof ArrasMob a && a.team() == team(); }
    @Override public boolean willAttack(LivingEntity e) { return super.willAttack(e) && !(form().kind == Kind.SHAPE); }

    public void setup(Form f, int team, int level) {
        entityData.set(FORM, f.index); entityData.set(TEAM, f.defTeam >= 0 ? f.defTeam : team);
        entityData.set(LEVEL, f.kind == Kind.BOSS ? 30 : level); timer = new float[0]; refresh(true);
    }
    void refresh(boolean full) {
        Form f = form(); int L = lvl();
        float hp = (float) (30 * f.hp * (1 + .09 * stat[2]) * (1 + .04 * L)), old = getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.2 * f.spd * (1 + .035 * stat[7]) / (1 + L * .004) * (f.has("boost") ? 1.3 : 1));
        setHealth(full ? hp : Math.min(hp, getHealth() + Math.max(0, hp - old)));
        refreshDimensions();
    }
    static int needXp(int l) { return ArrasForms.needXp(l); }

    @Override public void onKill(LivingEntity v) {
        Form f = form();
        if (f.has("necro") && v instanceof ArrasMob a && a.form().id.equals("square")) spawnDrone(v.position(), f);
        if (f.kind != Kind.TANK) return;
        addXp(v instanceof ArrasMob a ? a.form().xp + a.lvl() * 20 : (int) (v.getMaxHealth() * 3));
    }
    void addXp(int n) {
        xp += n;
        while (lvl() < ArrasForms.MAX_LEVEL && xp >= needXp(lvl())) {
            xp -= needXp(lvl()); entityData.set(LEVEL, lvl() + 1);
            int s; int tries = 0; do { s = random.nextInt(STATS); } while (stat[s] >= STAT_MAX && ++tries < 40);
            stat[s]++;
            Form f = form();
            if (!f.next.isEmpty() && lvl() >= f.upAt()) { Form nx = f.next.get(random.nextInt(f.next.size())); entityData.set(FORM, nx.index); timer = new float[0]; }
            refresh(false); heal(getMaxHealth() * .25f);
        }
    }

    boolean droneRoom(Form f) { drones.removeIf(Entity::isRemoved); return drones.size() < f.cap; }
    void spawnDrone(Vec3 at, Form f) {
        if (!droneRoom(f)) return;
        BProj p = new BProj(BattleMobs.PROJ.get(), level()).init(BProj.DRONE, ArrasForms.TEAM_COL[team()], .4f);
        p.setOwner(this); p.dmg = 3; p.pen = 8; p.life = Integer.MAX_VALUE; p.speed = .7f; p.setPos(at); level().addFreshEntity(p); drones.add(p);
    }

    LivingEntity pick() {
        double r = Math.max(24, form().range * 1.6); LivingEntity best = null; double bs = 1e18;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), this::willAttack)) {
            double s = distanceToSqr(e) * (e instanceof ArrasMob a && a.form().kind == Kind.SHAPE ? 4 : 1);
            if (s < bs) { bs = s; best = e; }
        }
        return best;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Form f = form(); double sp = getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (f.kind == Kind.SHAPE) {
            if (tickCount % 120 == 0) heading = random.nextDouble() * 6.28;
            steer(new Vec3(Math.cos(heading), 0, Math.sin(heading)), sp * .4); return;
        }
        if (tickCount % 10 == 0 || getTarget() == null || !getTarget().isAlive()) setTarget(pick());
        LivingEntity t = getTarget();
        float aim = getYRot(), keep = getYRot();
        if (t != null) {
            Vec3 d = t.position().subtract(position()); double dist = Math.hypot(d.x, d.z);
            aim = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
            if (f.kind == Kind.SENTRY) {}
            else if (f.has("smash") || f.kind == Kind.CRASHER) steer(d, sp);
            else {
                if (tickCount % 80 == 0) strafe = -strafe;
                if (dist > f.range) steer(d, sp); else if (dist < f.range * .6) steer(d.scale(-1), sp);
                else steer(new Vec3(-d.z * strafe, 0, d.x * strafe), sp * .7);
            }
        } else if (f.kind != Kind.SENTRY) {
            if (tickCount % 100 == 0) heading = random.nextDouble() * 6.28;
            if (tickCount % 200 < 80) steer(new Vec3(Math.cos(heading), 0, Math.sin(heading)), sp * .4);
        }
        if (!f.has("smash") || t == null) { float cur = keep, nw = f.has("spin") ? cur + 25 : t != null ? Mth.approachDegrees(cur, aim, 24) : cur; setYRot(nw); yBodyRot = nw; yHeadRot = nw; }
        // auto turrets track independently
        float ay = t != null ? aim : getYRot();
        float na = Mth.approachDegrees(autoYaw(), ay, 30); if (Math.abs(na - autoYaw()) > .5f) entityData.set(AUTO, na);
        fireGuns(f, t);
        // contact damage
        if (--bodyCd <= 0) {
            bodyCd = 10; float bd = (float) (3 * f.bd * (1 + .12 * stat[1]) * (1 + .03 * lvl()));
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(.05), this::willAttack)) {
                hit(e, bd); Vec3 k = e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.5); e.setDeltaMovement(e.getDeltaMovement().add(k.x, .15, k.z));
            }
        }
        if (tickCount % 20 == 0 && getHealth() < getMaxHealth()) heal(.3f + .3f * stat[0]);
    }

    void fireGuns(Form f, LivingEntity t) {
        if (f.guns.length == 0) return;
        if (timer.length != f.guns.length) { timer = new float[f.guns.length]; for (int i = 0; i < timer.length; i++) timer[i] = 18 * f.guns[i].rel * f.guns[i].dly; }
        double dist = t == null ? 0 : distanceTo(t);
        for (int i = 0; i < f.guns.length; i++) {
            G g = f.guns[i];
            if (timer[i] > 0) { timer[i]--; continue; }
            if (t == null) continue;
            if (!g.auto && g.type != 1 && g.type != 3 && (Math.abs(Mth.wrapDegrees(getYRot() - aimTo(t))) > 22 || dist > f.range * 1.5 + 8)) continue;
            if (g.auto && dist > f.range * 1.5 + 8) continue;
            if ((g.type == 1 || g.type == 3) && !droneRoom(f)) { timer[i] = 10; continue; }
            fire(g, t); timer[i] = (float) (14 * g.rel * Math.pow(.93, stat[6]));
        }
    }
    float aimTo(Entity t) { Vec3 d = t.position().subtract(position()); return (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI); }

    void fire(G g, LivingEntity t) {
        Form f = form(); double R = f.r * scale(), rad;
        float base = g.auto ? autoYaw() : getYRot(), yaw = base + g.ang + (random.nextFloat() - .5f) * g.spread * 115f;
        double y0 = Math.toRadians(getYRot()), y1 = Math.toRadians(yaw);
        Vec3 fw = new Vec3(-Math.sin(y1), 0, Math.cos(y1)), pp = new Vec3(Math.cos(y1), 0, Math.sin(y1));
        Vec3 c = position().add(0, getBbHeight() * .5, 0);
        if (g.auto) c = c.add(Math.cos(y0) * g.ox * R + -Math.sin(y0) * g.oz * R, 0, Math.sin(y0) * g.ox * R + Math.cos(y0) * g.oz * R);
        Vec3 m = c.add(pp.scale(g.off * R)).add(fw.scale(g.len * R));
        float dmg = (float) (7 * g.dmg * (1 + .1 * stat[5]) * (1 + .03 * lvl()));
        int col = ArrasForms.TEAM_COL[team()];
        int kind = switch (g.type) { case 1 -> BProj.DRONE; case 2 -> BProj.TRAP; case 3 -> BProj.MINION; case 4 -> BProj.SWARM; default -> BProj.BULLET; };
        float size = Math.min(1.6f, .25f * g.size * (f.r / .45f) * (1 + lvl() * .01f));
        BProj p = new BProj(BattleMobs.PROJ.get(), level()).init(kind, col, size);
        p.setOwner(this); p.dmg = dmg; p.setPos(m);
        float spd = (float) (1.1 * g.spd * (1 + .06 * stat[3]));
        p.speed = spd; p.pen = 1 + g.pen + stat[4] / 3; p.life = 28;
        switch (kind) {
            case BProj.DRONE -> { p.dmg = dmg * .8f; p.pen = 8 + stat[4]; p.life = Integer.MAX_VALUE; p.speed = .7f * g.spd; spd = p.speed; drones.add(p); }
            case BProj.MINION -> { p.dmg = dmg; p.pen = 14 + stat[4]; p.life = Integer.MAX_VALUE; p.speed = .6f; spd = .6f; drones.add(p); }
            case BProj.TRAP -> { p.life = 320; p.pen = 5 + g.pen + stat[4]; }
            case BProj.SWARM -> { p.life = 70; p.dmg = dmg * .7f; spd = .8f * g.spd; p.speed = spd; p.pen = 1; }
            default -> {}
        }
        p.setDeltaMovement(fw.scale(spd));
        level().addFreshEntity(p);
        // recoil
        setDeltaMovement(getDeltaMovement().subtract(fw.scale(.02 * g.dmg)));
    }

    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t); t.putString("f", form().id); t.putInt("t", team()); t.putInt("l", lvl()); t.putInt("x", xp); t.putIntArray("s", stat);
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t); Form f = ArrasForms.get(t.getString("f")); xp = t.getInt("x");
        int[] s = t.getIntArray("s"); System.arraycopy(s, 0, stat, 0, Math.min(s.length, STATS));
        entityData.set(FORM, f.index); entityData.set(TEAM, t.getInt("t")); entityData.set(LEVEL, Math.max(1, t.getInt("l"))); refresh(false);
    }
}
