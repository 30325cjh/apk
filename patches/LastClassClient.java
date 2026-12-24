package kr.lastclass.client;

import kr.lastclass.LastClass;
import kr.lastclass.ModEntities;
import kr.lastclass.client.model.SpecterModel;
import kr.lastclass.client.model.AshChaserModel;
import kr.lastclass.client.model.AshChaserModelLayers;
import kr.lastclass.client.model.SpecterModelLayers;
import kr.lastclass.client.renderer.SpecterRenderer;
import kr.lastclass.client.renderer.AshChaserRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

public final class LastClassClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(SpecterModelLayers.MAIN, SpecterModel::createLayer);
        ModelLayerRegistry.registerModelLayer(AshChaserModelLayers.MAIN, AshChaserModel::createLayer);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.EMPTY_SEAT,
                context -> new SpecterRenderer<>(context, LastClass.id("textures/entity/empty_seat.png"), 0.32F));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.HOMEROOM_WATCHER,
                context -> new SpecterRenderer<>(context, LastClass.id("textures/entity/student_echo.png"), 0.42F));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.HALLWAY_CHASER,
                AshChaserRenderer::new);

        // 26.4 HUD element: a brief crimson veil during the final blackout.
        HudElementRegistry.addLast(LastClass.id("red_memory_flash"), graphics -> {
            var player = Minecraft.getInstance().player;
            if (player != null && player.hasEffect(MobEffects.BLINDNESS)) {
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0x99A00000);
            }
        });
    }
}
