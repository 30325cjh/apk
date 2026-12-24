package kr.lastclass;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LastClass implements ModInitializer {
    public static final String MOD_ID = "lastclass";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModBlocks.initialize();
        ModEntities.initialize();
        ModItems.initialize();
        ModSounds.initialize();
        StoryInteractions.initialize();
        LOGGER.info("잔화: 마지막 종례 — 기억의 뒷면이 열립니다.");
    }
}
