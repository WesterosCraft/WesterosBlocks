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

    public static void register() {
        SEAT = Platform.INSTANCE.registerEntity("chair_entity",
                EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                        .sized(0.5F, 0.5F)
                        .passengerAttachments(0.7F));
    }
}
