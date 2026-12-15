package com.example.battlemobs.client;

import com.example.battlemobs.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tints each spawn card by mob so cards are tellable apart. */
@Mod.EventBusSubscriber(modid = BattleMobs.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CardColors {
    @SubscribeEvent public static void reg(RegisterColorHandlersEvent.Item e) {
        e.register((s, i) -> {
            CompoundTag t = s.getTag(); if (t == null) return 0xFFFFFF;
            String fam = t.getString("fam"), v = t.getString("var"); int team = t.getInt("team");
            switch (fam) {
                case "weaponball": return WeaponBall.W.valueOf(v.toUpperCase()).color;
                case "shogi": return (team == 1 ? 0xB0763A : 0xF0D080) ^ (ShogiMob.Piece.valueOf(v.toUpperCase()).ordinal() * 0x050301 & 0x3F3F3F);
                case "agar": return 0x66FFCC;
                case "slither": return 0x66FF44;
                default: {
                    ArrasForms.Form f = ArrasForms.get(v);
                    int base = f.color >= 0 ? f.color : ArrasForms.TEAM_COL[team];
                    float[] hsb = java.awt.Color.RGBtoHSB(base >> 16 & 255, base >> 8 & 255, base & 255, null);
                    float h = (hsb[0] + (f.index * 0.618034f % 1f) * 0.12f) % 1f;
                    return java.awt.Color.HSBtoRGB(h, Math.max(.5f, hsb[1]), .55f + .45f * ((f.index * 37 % 10) / 10f)) & 0xFFFFFF;
                }
            }
        }, BattleMobs.CARD.get());
    }
}
