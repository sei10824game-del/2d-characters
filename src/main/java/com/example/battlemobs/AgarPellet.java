package com.example.battlemobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Ejected agar mass; any cell that touches it absorbs it. */
public class AgarPellet extends Entity {
    static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(AgarPellet.class, EntityDataSerializers.INT);
    public AgarPellet(EntityType<? extends AgarPellet> t, Level l) { super(t, l); }
    @Override protected void defineSynchedData() { entityData.define(COLOR, 0xFF00FF); }
    public void setColor(int group) { entityData.set(COLOR, AgarCell.colorOf(group)); }
    public int color() { return entityData.get(COLOR); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement(); move(MoverType.SELF, v); setDeltaMovement(v.scale(0.9));
        if (level().isClientSide) return;
        if (tickCount > 600) { discard(); return; }
        for (AgarCell c : level().getEntitiesOfClass(AgarCell.class, getBoundingBox().inflate(0.1))) { c.gain(1.6f); discard(); return; }
    }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
