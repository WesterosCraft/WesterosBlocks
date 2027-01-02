package com.westerosblocks.client;

import com.westerosblocks.entity.ModEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Which renderer draws each of the mod's entities. Each loader's client start-up passes its own registry. */
public final class ModRenderers {
    private ModRenderers() {
    }

    @FunctionalInterface
    public interface EntityRegistry {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> renderer);
    }

    public static void entities(EntityRegistry registry) {
        registry.register(ModEntities.SEAT.get(), NoopRenderer::new);
    }
}
