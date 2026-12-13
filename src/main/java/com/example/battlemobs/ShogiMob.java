package com.example.battlemobs;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** Shogi piece: hops between block cells following its real move set; landing on an enemy hurts it. */
public class ShogiMob extends BMob {
    static final int[][] OR = {{0,1},{1,0},{0,-1},{-1,0}}, DI = {{1,1},{1,-1},{-1,-1},{-1,1}},
        K8 = {{0,1},{1,1},{1,0},{1,-1},{0,-1},{-1,-1},{-1,0},{-1,1}},
        GD = {{0,1},{1,1},{-1,1},{1,0},{-1,0},{0,-1}}, SV = {{0,1},{1,1},{-1,1},{1,-1},{-1,-1}};
    static int[][] cat(int[][] a, int[][] b) { int[][] r = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, r, a.length, b.length); return r; }

    public enum Piece {
        KING("王", "玉", 60, 10, new int[0][], K8, null), ROOK("飛", "飛", 34, 9, OR, new int[0][], "DRAGON"),
        BISHOP("角", "角", 30, 8, DI, new int[0][], "HORSE"), GOLD("金", "金", 32, 7, new int[0][], GD, null),
        SILVER("銀", "銀", 28, 6, new int[0][], SV, "PSILVER"), KNIGHT("桂", "桂", 24, 6, new int[0][], new int[][]{{1,2},{-1,2}}, "PKNIGHT"),
        LANCE("香", "香", 24, 6, new int[][]{{0,1}}, new int[0][], "PLANCE"), PAWN("歩", "歩", 20, 5, new int[0][], new int[][]{{0,1}}, "TOKIN"),
        DRAGON("龍", "龍", 50, 14, OR, DI, null), HORSE("馬", "馬", 46, 12, DI, OR, null),
        PSILVER("全", "全", 36, 8, new int[0][], GD, null), PKNIGHT("圭", "圭", 32, 8, new int[0][], GD, null),
        PLANCE("杏", "杏", 32, 8, new int[0][], GD, null), TOKIN("と", "と", 28, 7, new int[0][], GD, null);
        public final String kanji, kanjiEnemy, promo; public final int hp, dmg; final int[][] slide, step;
        Piece(String k, String ke, int hp, int dmg, int[][] sl, int[][] st, String p) { kanji = k; kanjiEnemy = ke; this.hp = hp; this.dmg = dmg; slide = sl; step = st; promo = p; }
    }
    public static final int PROMOTE_AFTER = 8, HOP = 8;
    static final EntityDataAccessor<Integer> PIECE = SynchedEntityData.defineId(ShogiMob.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> TEAM = SynchedEntityData.defineId(ShogiMob.class, EntityDataSerializers.INT);

    int cd = 20, hopT, moves, fx = 0, fz = 1; Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

    public ShogiMob(EntityType<? extends ShogiMob> t, Level l) { super(t, l); }
    public static AttributeSupplier.Builder attrs() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.2); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(PIECE, 0); entityData.define(TEAM, 0); }
    public Piece piece() { return Piece.values()[entityData.get(PIECE)]; }
    public int team() { return entityData.get(TEAM); }
    public void setup(Piece p, int team) {
        entityData.set(PIECE, p.ordinal()); entityData.set(TEAM, team);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(p.hp); setHealth(p.hp);
    }
    @Override public boolean friendly(Entity o) { return o instanceof ShogiMob s ? s.team() == team() : team() == 0 && o instanceof Player; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isNoGravity() { return hopT > 0 || super.isNoGravity(); }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (hopT > 0) {
            hopT--; double p = 1 - hopT / (double) HOP;
            Vec3 v = from.lerp(to, p);
            setPos(v.x, v.y + Math.sin(p * Math.PI) * (piece() == Piece.KNIGHT ? 1.4 : 0.6), v.z);
            setDeltaMovement(Vec3.ZERO);
            if (hopT == 0) land();
            return;
        }
        if (cd-- > 0) return;
        LivingEntity t = nearest(24);
        if (t == null) { cd = 10; return; }
        Vec3 d = t.position().subtract(position());
        if (Math.abs(d.x) > Math.abs(d.z)) { fx = (int) Math.signum(d.x); fz = 0; } else { fx = 0; fz = (int) Math.signum(d.z); }
        float yaw = (float) (Math.atan2(-fx, fz) * 180 / Math.PI); setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
        Vec3 best = null; double bd = d.horizontalDistanceSqr(); boolean cap = false;
        for (Vec3 c : cells()) {
            boolean enemy = enemyAt(c) != null;
            double dd = t.position().subtract(c).horizontalDistanceSqr();
            if (enemy && !cap) { best = c; cap = true; bd = -1; } else if (!cap && dd < bd) { best = c; bd = dd; }
        }
        if (best != null) { from = position(); to = best; hopT = piece() == Piece.KNIGHT ? HOP + 2 : HOP; }
        cd = 25;
    }

    void land() {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, cellBox(to), this::willAttack)) {
            hit(e, piece().dmg); e.setDeltaMovement(e.getDeltaMovement().add(fx * 0.4, 0.4, fz * 0.4));
        }
        if (++moves >= PROMOTE_AFTER && piece().promo != null) {
            Piece np = Piece.valueOf(piece().promo); entityData.set(PIECE, np.ordinal());
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(np.hp); heal(np.hp);
        }
    }
    AABB cellBox(Vec3 c) { return new AABB(c.x - .45, c.y, c.z - .45, c.x + .45, c.y + 1.5, c.z + .45); }
    LivingEntity enemyAt(Vec3 c) { return level().getEntitiesOfClass(LivingEntity.class, cellBox(c), this::willAttack).stream().findFirst().orElse(null); }
    boolean friendAt(Vec3 c) { return !level().getEntitiesOfClass(ShogiMob.class, cellBox(c), s -> s != this && friendly(s)).isEmpty(); }

    /** Standable cell reachable by block check, or null. */
    Vec3 cell(int x, int y, int z) {
        for (int dy : new int[]{0, 1, -1, -2}) {
            BlockPos p = new BlockPos(x, y + dy, z);
            if (level().getBlockState(p).getCollisionShape(level(), p).isEmpty()
                && level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()
                && !level().getBlockState(p.below()).getCollisionShape(level(), p.below()).isEmpty())
                return new Vec3(x + .5, p.getY(), z + .5);
        }
        return null;
    }
    List<Vec3> cells() {
        List<Vec3> r = new ArrayList<>(); BlockPos b = blockPosition(); Piece p = piece();
        for (int[] s : p.step) { Vec3 c = cell(b.getX() + w(s)[0], b.getY(), b.getZ() + w(s)[1]); if (c != null && !friendAt(c)) r.add(c); }
        for (int[] s : p.slide) for (int k = 1; k <= 8; k++) {
            int[] w = w(new int[]{s[0] * k, s[1] * k}); Vec3 c = cell(b.getX() + w[0], b.getY(), b.getZ() + w[1]);
            if (c == null || friendAt(c)) break; r.add(c); if (enemyAt(c) != null) break;
        }
        return r;
    }
    /** local (right, forward) -> world offset */
    int[] w(int[] s) { return new int[]{-fz * s[0] + fx * s[1], fx * s[0] + fz * s[1]}; }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("p", entityData.get(PIECE)); t.putInt("t", team()); t.putInt("m", moves); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(PIECE, t.getInt("p")); entityData.set(TEAM, t.getInt("t")); moves = t.getInt("m"); }
}
