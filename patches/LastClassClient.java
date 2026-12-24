package kr.lastclass.client;

import kr.lastclass.LastClass;
import kr.lastclass.ModEntities;
import kr.lastclass.client.model.SpecterModel;
import kr.lastclass.client.model.SpecterModelLayers;
import kr.lastclass.client.renderer.SpecterRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

public final class LastClassClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(SpecterModelLayers.MAIN, SpecterModel::createLayer);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.EMPTY_SEAT,
                context -> new SpecterRenderer<>(context, LastClass.id("textures/entity/empty_seat.png"), 0.32F));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.HOMEROOM_WATCHER,
                context -> new SpecterRenderer<>(context, LastClass.id("textures/entity/homeroom_watcher.png"), 0.42F));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.HALLWAY_CHASER,
                context -> new SpecterRenderer<>(context, LastClass.id("textures/entity/homeroom_watcher.png"), 0.48F));
    }
}
