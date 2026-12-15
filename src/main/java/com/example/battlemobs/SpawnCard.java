package com.example.battlemobs;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** One item for every mob: NBT fam/var/team. Right-click air cycles the team. */
public class SpawnCard extends Item {
    public SpawnCard() { super(new Item.Properties().stacksTo(64)); }
    public static ItemStack of(String fam, String var, int team) {
        ItemStack s = new ItemStack(BattleMobs.CARD.get()); CompoundTag t = s.getOrCreateTag(); t.putString("fam", fam); t.putString("var", var); t.putInt("team", team); return s;
    }
    @Override public Component getName(ItemStack s) {
        CompoundTag t = s.getTag(); if (t == null) return super.getName(s);
        return Component.literal(t.getString("fam") + ": " + t.getString("var").replace("_", " ") + " [" + (t.getInt("team") == 0 && !t.getString("fam").equals("arras") ? "A" : t.getInt("team")) + "]");
    }
    @Override public InteractionResult useOn(UseOnContext c) {
        Level l = c.getLevel(); CompoundTag t = c.getItemInHand().getTag(); if (t == null) return InteractionResult.PASS;
        if (!l.isClientSide) {
            Entity e = Spawn.make(l, t.getString("fam"), t.getString("var"), t.getInt("team"));
            if (e != null) {
                var p = c.getClickedPos().relative(c.getClickedFace());
                e.moveTo(p.getX() + .5, p.getY(), p.getZ() + .5, c.getPlayer() == null ? 0 : c.getPlayer().getYRot(), 0);
                l.addFreshEntity(e);
                if (c.getPlayer() == null || !c.getPlayer().getAbilities().instabuild) c.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack s = p.getItemInHand(h); CompoundTag t = s.getTag();
        if (t != null && !l.isClientSide) t.putInt("team", (t.getInt("team") + 1) % Spawn.teams(t.getString("fam")));
        return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
    }
}
