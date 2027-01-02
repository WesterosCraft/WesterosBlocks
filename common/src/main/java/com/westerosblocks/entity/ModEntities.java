package com.westerosblocks.entity;

import com.westerosblocks.platform.Platform;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

/** The mod's entity types. Their names are part of the world contract. */
public final class ModEntities {
    private ModEntities() {
    }

    public static Supplier<EntityType<SeatEntity>> SEAT;

    public static Supplier<EntityType<RopeEntity>> ROPE;

    public static void register() {
        ROPE = Platform.INSTANCE.registerEntity("rope_entity",
                EntityType.Builder.<RopeEntity>of(RopeEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                        // Seen from 12 chunks; ropes stand still, so they are sent rarely
                        .clientTrackingRange(12).updateInterval(20));
        SEAT = Platform.INSTANCE.registerEntity("chair_entity",
                EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                        .sized(0.5F, 0.5F)
                        .passengerAttachments(0.7F));
    }
}
