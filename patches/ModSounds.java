package kr.lastclass;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Original procedural horror sound events. */
public final class ModSounds {
    public static final SoundEvent ASH_WIND = register("ash_wind");
    public static final SoundEvent PANIC_HEARTBEAT = register("panic_heartbeat");
    public static final SoundEvent FIRE_CRACKLE = register("fire_crackle");
    public static final SoundEvent WRONG_BELL = register("wrong_bell");

    private static SoundEvent register(String path) {
        var id = LastClass.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void initialize() { }
    private ModSounds() { }
}
