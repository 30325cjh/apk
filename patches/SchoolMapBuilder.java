package kr.lastclass.world;

import kr.lastclass.ModBlocks;
import kr.lastclass.ModEntities;
import kr.lastclass.ModItems;
import kr.lastclass.entity.EmptySeatEntity;
import kr.lastclass.entity.HomeroomWatcherEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Large 4-storey Seongrim High School set piece with a complete yard.
 * The area is intentionally excavated first so the structure can be summoned
 * in caves or underground; the player is placed in the entrance courtyard.
 */
public final class SchoolMapBuilder {
    private static final int YARD_MIN_X = -14;
    private static final int YARD_MAX_X = 70;
    private static final int YARD_MIN_Z = -16;
    private static final int YARD_MAX_Z = 62;
    private static final int CLEAR_HEIGHT = 38;
    private static final int WIDTH = 56;
    private static final int DEPTH = 44;
    private static final int FLOOR_GAP = 7;

    public static void build(ServerLevel level, BlockPos origin, Player player) {
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();
        BlockPos marker = at(origin, right, forward, 28, 23, 22);
        if (level.getBlockState(marker).is(ModBlocks.LAST_BELL)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§8[404호] §7이 학교는 이미 이곳에 남아 있다."));
            return;
        }

        // Carve the entire playable volume. This makes the summon deterministic
        // even when the player starts inside a cave or beneath a mountain.
        for (int x = YARD_MIN_X; x <= YARD_MAX_X; x++) {
            for (int z = YARD_MIN_Z; z <= YARD_MAX_Z; z++) {
                for (int y = 0; y < CLEAR_HEIGHT; y++) {
                    set(level, origin, right, forward, x, y, z, Blocks.AIR.defaultBlockState());
                }
                set(level, origin, right, forward, x, -1, z, ModBlocks.CRACKED_FLOOR.defaultBlockState());
            }
        }

        // Ash-covered schoolyard, approach road and a broken running track.
        for (int x = YARD_MIN_X; x <= YARD_MAX_X; x++) {
            for (int z = YARD_MIN_Z; z <= YARD_MAX_Z; z++) {
                boolean track = x < -5 || x > 61 || z < -7 || z > 53;
                boolean ashPatch = ((x * 13 + z * 7) & 15) < 3;
                BlockState ground = track ? ModBlocks.CRACKED_FLOOR.defaultBlockState()
                        : ashPatch ? ModBlocks.CHARRED_WALL.defaultBlockState()
                        : ModBlocks.SCHOOL_FLOOR.defaultBlockState();
                set(level, origin, right, forward, x, 0, z, ground);
            }
        }

        // Main school: four floors, each with a corridor, classrooms and service rooms.
        for (int floor = 0; floor < 4; floor++) {
            int base = floor * FLOOR_GAP;
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    set(level, origin, right, forward, x, base, z,
                            ((x + z + floor) % 9 == 0)
                                    ? ModBlocks.CRACKED_FLOOR.defaultBlockState()
                                    : ModBlocks.SCHOOL_FLOOR.defaultBlockState());
                    if (floor < 3) {
                        set(level, origin, right, forward, x, base + 6, z,
                                ModBlocks.SCHOOL_CEILING.defaultBlockState());
                    }
                }
            }

            for (int y = 1; y <= 5; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    set(level, origin, right, forward, x, base + y, 0, ModBlocks.CHARRED_WALL.defaultBlockState());
                    set(level, origin, right, forward, x, base + y, DEPTH - 1, ModBlocks.CHARRED_WALL.defaultBlockState());
                }
                for (int z = 0; z < DEPTH; z++) {
                    set(level, origin, right, forward, 0, base + y, z, ModBlocks.CHARRED_WALL.defaultBlockState());
                    set(level, origin, right, forward, WIDTH - 1, base + y, z, ModBlocks.CHARRED_WALL.defaultBlockState());
                }
            }

            // Interior room dividers leave wide doorways into the long corridor.
            for (int x : new int[]{18, 37}) {
                for (int z = 2; z < DEPTH - 2; z++) {
                    if (z >= 18 && z <= 22) continue;
                    for (int y = 1; y <= 4; y++) {
                        set(level, origin, right, forward, x, base + y, z,
                                (floor == 3 && x == 37) ? ModBlocks.CHARRED_WALL.defaultBlockState()
                                        : ModBlocks.CHARRED_WALL.defaultBlockState());
                    }
                }
            }
            for (int z : new int[]{14, 29}) {
                for (int x = 2; x < WIDTH - 2; x++) {
                    if (x >= 25 && x <= 31) continue;
                    for (int y = 1; y <= 4; y++) {
                        set(level, origin, right, forward, x, base + y, z,
                                floor == 3 && z == 29
                                        ? ModBlocks.CHARRED_WALL.defaultBlockState()
                                        : ModBlocks.CHARRED_WALL.defaultBlockState());
                    }
                }
            }

            // Windows are placed in broken, irregular groups rather than as a flat wall.
            for (int x = 4; x < WIDTH - 4; x += 7) {
                for (int y = 2; y <= 4; y++) {
                    if ((x + floor) % 3 != 0) {
                        set(level, origin, right, forward, x, base + y, 0, ModBlocks.CLOUDY_WINDOW.defaultBlockState());
                        set(level, origin, right, forward, x + 1, base + y, DEPTH - 1, ModBlocks.CLOUDY_WINDOW.defaultBlockState());
                    }
                }
            }

            // Rows of desks in classrooms; several are overturned or burned.
            for (int z : new int[]{5, 8, 11, 32, 35, 38}) {
                for (int x : new int[]{4, 8, 12, 23, 27, 31, 42, 46, 50}) {
                    if ((x + z + floor) % 5 == 0) continue;
                    BlockState desk = (floor == 3 && (x + z) % 2 == 0)
                            ? ModBlocks.CHARRED_WALL.defaultBlockState()
                            : ModBlocks.CLASS_DESK.defaultBlockState();
                    set(level, origin, right, forward, x, base + 1, z, desk);
                    set(level, origin, right, forward, x, base + 2, z, ModBlocks.DESK_TOP.defaultBlockState());
                }
            }

            // A walkable block-step stairwell joins every floor.
            for (int step = 0; step < 6; step++) {
                set(level, origin, right, forward, 4 + step, base + step + 1, 20,
                        ModBlocks.SCHOOL_FLOOR.defaultBlockState());
                set(level, origin, right, forward, 4 + step, base + step + 1, 21,
                        ModBlocks.SCHOOL_FLOOR.defaultBlockState());
            }

            // Distinct room dressing by floor.
            for (int y = 1; y <= 3; y++) {
                set(level, origin, right, forward, 48, base + y, 5, ModBlocks.ARCHIVE_SHELF.defaultBlockState());
                set(level, origin, right, forward, 49, base + y, 5, ModBlocks.ARCHIVE_SHELF.defaultBlockState());
            }
            set(level, origin, right, forward, 27, base + 1, 7, ModBlocks.BELL_STAND.defaultBlockState());
            if (floor == 3) {
                // Fire door on the fourth floor; only the matching keyring can open it.
                for (int y = 1; y <= 4; y++) {
                    for (int z = 18; z <= 22; z++) {
                        set(level, origin, right, forward, 40, base + y, z, ModBlocks.SEALED_GATE.defaultBlockState());
                    }
                }
                set(level, origin, right, forward, 28, base + 1, 22, ModBlocks.BELL_STAND.defaultBlockState());
                set(level, origin, right, forward, 28, base + 2, 22, ModBlocks.LAST_BELL.defaultBlockState());
                set(level, origin, right, forward, 29, base + 1, 35, ModBlocks.FINAL_SEAT.defaultBlockState());
            }
        }

        // Burnt annex and roof-access corridor.
        for (int x = 38; x < WIDTH - 1; x++) {
            for (int z = 16; z < DEPTH - 1; z++) {
                if ((x + z) % 3 == 0) {
                    set(level, origin, right, forward, x, 22, z, ModBlocks.CHARRED_WALL.defaultBlockState());
                }
                if ((x * 2 + z) % 5 == 0) {
                    set(level, origin, right, forward, x, 23, z, ModBlocks.ASH_WEB.defaultBlockState());
                }
            }
        }

        // Five required keepsakes are distributed across floors; the key and bell fragment
        // remain separate progression gates to prevent skipping the rooftop sequence.
        drop(level, at(origin, right, forward, 7, 1, 8), new ItemStack(ModItems.CLASS_PHOTO));
        drop(level, at(origin, right, forward, 46, 8, 8), new ItemStack(ModItems.TEACHER_NOTE));
        drop(level, at(origin, right, forward, 44, 15, 34), new ItemStack(ModItems.FIRE_REPORT));
        drop(level, at(origin, right, forward, 9, 22, 35), new ItemStack(ModItems.OLD_KEYRING));
        drop(level, at(origin, right, forward, 48, 22, 37), new ItemStack(ModItems.BELL_FRAGMENT));
        drop(level, at(origin, right, forward, 27, 8, 8), new ItemStack(ModItems.VOICE_CASSETTE));
        drop(level, at(origin, right, forward, 8, 15, 34), new ItemStack(ModItems.STUDENT_DIARY));
        drop(level, at(origin, right, forward, 47, 22, 8), new ItemStack(ModItems.REPLY_LETTER));
        drop(level, at(origin, right, forward, 29, 22, 35), new ItemStack(ModItems.LAST_PHOTO));

        spawnSeat(level, at(origin, right, forward, 24, 1, 9), 180.0F);
        spawnSeat(level, at(origin, right, forward, 45, 8, 31), 0.0F);
        spawnWatcher(level, at(origin, right, forward, 50, 15, 7), 180.0F);

        player.getInventory().add(new ItemStack(ModItems.SCHOOL_MAP));
        BlockPos entrance = at(origin, right, forward, 28, 1, -9);
        player.entityTags().removeIf(tag -> tag.startsWith("404_start_"));
        player.addTag("404_start_x=" + entrance.getX());
        player.addTag("404_start_y=" + entrance.getY());
        player.addTag("404_start_z=" + entrance.getZ());
        player.entityTags().removeIf(tag -> tag.startsWith("404_map_"));
        player.addTag("404_map_origin_x=" + origin.getX());
        player.addTag("404_map_origin_y=" + origin.getY());
        player.addTag("404_map_origin_z=" + origin.getZ());
        player.addTag("404_map_fx=" + forward.getStepX());
        player.addTag("404_map_fz=" + forward.getStepZ());
        player.addTag("404_map_rx=" + right.getStepX());
        player.addTag("404_map_rz=" + right.getStepZ());
        player.addTag("404_map_direction=" + forward.get2DDataValue());
        player.teleportTo(entrance.getX() + 0.5D, entrance.getY(), entrance.getZ() + 0.5D);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§8[404호] §7성림고등학교 운동장에 도착했다. 정문은 뒤에서 닫혔다. 1층부터 4층까지 다섯 유품과 화재 기록을 찾아라."));
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§8[주의] §7지형을 파내고 학교와 운동장을 세운다. 중요한 건축물이 있는 곳에서는 소환하지 마라."));
    }

    private static void spawnSeat(ServerLevel level, BlockPos pos, float yaw) {
        EmptySeatEntity entity = ModEntities.EMPTY_SEAT.create(level, EntitySpawnReason.TRIGGERED);
        if (entity == null) return;
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        entity.setYRot(yaw); entity.setYHeadRot(yaw); entity.setPersistenceRequired();
        level.addFreshEntity(entity);
    }

    private static void spawnWatcher(ServerLevel level, BlockPos pos, float yaw) {
        HomeroomWatcherEntity entity = ModEntities.HOMEROOM_WATCHER.create(level, EntitySpawnReason.TRIGGERED);
        if (entity == null) return;
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        entity.setYRot(yaw); entity.setYHeadRot(yaw); entity.setPersistenceRequired();
        level.addFreshEntity(entity);
    }

    private static BlockPos at(BlockPos origin, Direction right, Direction forward, int x, int y, int z) {
        return origin.offset(right.getStepX() * x + forward.getStepX() * z, y,
                right.getStepZ() * x + forward.getStepZ() * z);
    }

    private static void set(ServerLevel level, BlockPos origin, Direction right, Direction forward,
                            int x, int y, int z, BlockState state) {
        level.setBlock(at(origin, right, forward, x, y, z), state, 3);
    }

    private static void drop(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private SchoolMapBuilder() { }
}
