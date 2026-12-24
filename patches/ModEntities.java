package kr.lastclass;

import kr.lastclass.entity.EmptySeatEntity;
import kr.lastclass.entity.HomeroomWatcherEntity;
import kr.lastclass.entity.HallwayChaserEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final ResourceKey<EntityType<?>> EMPTY_SEAT_KEY = key("empty_seat");
    public static final ResourceKey<EntityType<?>> HOMEROOM_WATCHER_KEY = key("homeroom_watcher");
    public static final ResourceKey<EntityType<?>> HALLWAY_CHASER_KEY = key("hallway_chaser");

    public static final EntityType<EmptySeatEntity> EMPTY_SEAT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, EMPTY_SEAT_KEY,
            EntityType.Builder.of(EmptySeatEntity::new, MobCategory.MONSTER)
                    .sized(0.62F, 1.92F).clientTrackingRange(10).updateInterval(2).build(EMPTY_SEAT_KEY));

    public static final EntityType<HomeroomWatcherEntity> HOMEROOM_WATCHER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, HOMEROOM_WATCHER_KEY,
            EntityType.Builder.of(HomeroomWatcherEntity::new, MobCategory.MONSTER)
                    .sized(0.72F, 2.15F).clientTrackingRange(12).updateInterval(2).build(HOMEROOM_WATCHER_KEY));

    public static final EntityType<HallwayChaserEntity> HALLWAY_CHASER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, HALLWAY_CHASER_KEY,
            EntityType.Builder.of(HallwayChaserEntity::new, MobCategory.MONSTER)
                    .sized(0.78F, 2.25F).clientTrackingRange(16).updateInterval(1).build(HALLWAY_CHASER_KEY));

    private static ResourceKey<EntityType<?>> key(String path) {
        return ResourceKey.create(Registries.ENTITY_TYPE, LastClass.id(path));
    }

    public static void initialize() {
        FabricDefaultAttributeRegistry.register(EMPTY_SEAT, EmptySeatEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(HOMEROOM_WATCHER, HomeroomWatcherEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(HALLWAY_CHASER, HallwayChaserEntity.createAttributes());
    }

    private ModEntities() { }
}
