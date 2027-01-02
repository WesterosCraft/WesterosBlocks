package com.westerosblocks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * An unseen entity a player rides to sit on a chair or bench. It appears when the player sits
 * and goes when they stand up.
 */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Sits {@code player} on the block at {@code pos}, on the seat already there if there is one. */
    public static InteractionResult sit(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server) {
            List<SeatEntity> seats = server.getEntities(ModEntities.SEAT.get(), new AABB(pos), seat -> true);
            SeatEntity seat = seats.isEmpty()
                    ? ModEntities.SEAT.get().spawn(server, pos, EntitySpawnReason.TRIGGERED)
                    : seats.getFirst();
            if (seat != null) {
                player.startRiding(seat);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide()) {
            discard();
        }
    }
}
