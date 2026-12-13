package com.example.battlemobs;

import java.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;

/** Builds any mob of the mod from (family, variant, team). */
public final class Spawn {
    public static final List<String> FAMILIES = List.of("shogi", "weaponball", "agar", "slither", "arras");

    public static List<String> variants(String fam) {
        List<String> r = new ArrayList<>();
        switch (fam) {
            case "shogi" -> { for (ShogiMob.Piece p : ShogiMob.Piece.values()) r.add(p.name().toLowerCase()); }
            case "weaponball" -> { for (WeaponBall.W w : WeaponBall.W.values()) r.add(w.name().toLowerCase()); }
            case "agar" -> r.add("cell");
            case "slither" -> r.add("snake");
            case "arras" -> r.addAll(ArrasForms.BY_ID.keySet());
        }
        return r;
    }
    /** shogi 0=ally 1=enemy; weaponball 0=attacks everyone 1=spares weapon balls; arras 0-3 team colour. */
    public static int teams(String fam) { return switch (fam) { case "shogi", "weaponball" -> 2; case "arras" -> 4; default -> 1; }; }

    public static Entity make(Level l, String fam, String var, int team) {
        String v = var.toLowerCase();
        switch (fam) {
            case "shogi" -> { ShogiMob m = new ShogiMob(BattleMobs.SHOGI.get(), l); m.setup(ShogiMob.Piece.valueOf(v.toUpperCase()), team); return m; }
            case "weaponball" -> { WeaponBall m = new WeaponBall(BattleMobs.BALL.get(), l); m.setup(WeaponBall.W.valueOf(v.toUpperCase()), team == 0); m.setHealth(m.getMaxHealth()); return m; }
            case "agar" -> { AgarCell m = new AgarCell(BattleMobs.AGAR.get(), l); m.setGroup(m.getRandom().nextInt() | 1); m.setMass(10); m.setHealth(m.getMaxHealth()); return m; }
            case "slither" -> { SlitherMob m = new SlitherMob(BattleMobs.SLITHER.get(), l); m.setLen(40); m.setColor(java.awt.Color.HSBtoRGB(m.getRandom().nextFloat(), .7f, .95f) & 0xFFFFFF); m.setHealth(m.getMaxHealth()); return m; }
            case "arras" -> { ArrasMob m = new ArrasMob(BattleMobs.ARRAS.get(), l); m.setup(ArrasForms.get(v), team, 1); return m; }
        }
        return null;
    }
    private Spawn() {}
}
