package kr.lastclass.world;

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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Builds a compact, explorable school set-piece in front of the player. */
public final class SchoolMapBuilder {
    private static final int WIDTH = 40;
    private static final int DEPTH = 27;
    private static final int WALL_HEIGHT = 8;

    public static void build(ServerLevel level, BlockPos origin, Player player) {
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();

        BlockPos marker = at(origin, right, forward, 20, 1.0D, 13);
        if (level.getBlockState(marker).is(Blocks.CHISELED_STONE_BRICKS)
                && level.getBlockState(marker.above()).is(Blocks.BELL)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§8[잔화] §7이 학교의 문은 이미 열려 있다."));
            return;
        }

        // The school is intentionally almost unlit; the damaged wing is darker still.
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                set(level, origin, right, forward, x, 0, z,
                        ((x + z) % 7 == 0) ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                                : Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }

        for (int y = 1; y <= WALL_HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    boolean outer = x == 0 || x == WIDTH - 1 || z == 0 || z == DEPTH - 1;
                    if (outer && !isFrontDoor(x, z, y)) {
                        set(level, origin, right, forward, x, y, z, wallState(x, z, y));
                    }
                }
            }
        }

        // Main corridor divides classrooms from the front and rear wings.
        for (int x = 1; x < WIDTH - 1; x++) {
            for (int y = 1; y <= 6; y++) {
                if (!isDoorOpening(x)) {
                    set(level, origin, right, forward, x, y, 10, Blocks.DYED_TERRACOTTA.white().defaultBlockState());
                    set(level, origin, right, forward, x, y, 15, Blocks.DYED_TERRACOTTA.white().defaultBlockState());
                }
            }
        }

        // Classroom dividers, plus a narrow archive/staff-room wing.
        for (int z : new int[]{2, 5, 8, 17, 20, 23}) {
            for (int y = 1; y <= 6; y++) {
                if (z == 5 || z == 20) continue;
                for (int x : new int[]{13, 26}) {
                    if (y > 2 || (x + z) % 2 == 0) {
                        set(level, origin, right, forward, x, y, z, Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
                    }
                }
            }
        }

        // Locked gate. The keyring is placed just outside it to avoid a long backtrack.
        for (int z = 10; z <= 16; z++) {
            for (int y = 1; y <= 3; y++) {
                set(level, origin, right, forward, 28, y, z, Blocks.IRON_BARS.defaultBlockState());
            }
        }

        // Burnt east annex: soot-darkened walls, cobwebs and broken roof sections.
        for (int x = 28; x < WIDTH - 1; x++) {
            for (int z = 1; z < DEPTH - 1; z++) {
                if ((x * 3 + z * 5) % 9 == 0) {
                    set(level, origin, right, forward, x, 1, z, Blocks.BLACKSTONE.defaultBlockState());
                }
                if ((x + z) % 11 == 0) {
                    set(level, origin, right, forward, x, 2, z, Blocks.COBWEB.defaultBlockState());
                }
            }
        }

        for (int x : new int[]{8, 20, 32}) {
            set(level, origin, right, forward, x, 5, 12, Blocks.CHAIN.defaultBlockState());
        }

        // Window strips.
        for (int x = 3; x < WIDTH - 3; x += 6) {
            for (int y = 3; y <= 5; y++) {
                set(level, origin, right, forward, x, y, 0, Blocks.STAINED_GLASS_PANE.gray().defaultBlockState());
                set(level, origin, right, forward, x, y, DEPTH - 1, Blocks.STAINED_GLASS_PANE.gray().defaultBlockState());
            }
        }

        // Partial roof; the annex has larger holes, exposing the dark sky.
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                if (x > 27 && (x + z) % 4 == 0) continue;
                if (x > 27 && z > 17 && (x + z) % 3 == 0) continue;
                set(level, origin, right, forward, x, WALL_HEIGHT + 1, z,
                        (x > 27) ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState());
            }
        }

        // Rows of desks in four classrooms.
        for (int z : new int[]{4, 7, 18, 22}) {
            for (int x : new int[]{4, 8, 17, 22, 31, 35}) {
                set(level, origin, right, forward, x, 1, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                set(level, origin, right, forward, x, 2, z, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
            }
        }

        for (int y = 1; y <= 3; y++) {
            set(level, origin, right, forward, 34, y, 21, Blocks.BOOKSHELF.defaultBlockState());
            set(level, origin, right, forward, 35, y, 21, Blocks.BOOKSHELF.defaultBlockState());
        }
        set(level, origin, right, forward, 20, 1, 13, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, origin, right, forward, 20, 2, 13, Blocks.BELL.defaultBlockState());

        // Clues lead from the classrooms into the sealed annex.
        drop(level, at(origin, right, forward, 5, 1.15D, 6), new ItemStack(ModItems.CLASS_PHOTO));
        drop(level, at(origin, right, forward, 18, 1.15D, 3), new ItemStack(ModItems.TEACHER_NOTE));
        drop(level, at(origin, right, forward, 34, 1.15D, 19), new ItemStack(ModItems.FIRE_REPORT));
        drop(level, at(origin, right, forward, 35, 1.15D, 23), new ItemStack(ModItems.BELL_FRAGMENT));
        drop(level, at(origin, right, forward, 25, 1.15D, 13), new ItemStack(ModItems.OLD_KEYRING));

        spawnEmptySeat(level, at(origin, right, forward, 7, 1.0D, 18), 180.0F);
        spawnEmptySeat(level, at(origin, right, forward, 22, 1.0D, 4), 180.0F);
        spawnWatcher(level, at(origin, right, forward, 34, 1.0D, 8), 0.0F);

        player.getInventory().add(new ItemStack(ModItems.SCHOOL_MAP));
        level.playSound(null, marker, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 0.72F, 0.50F);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§8[잔화] §7오래된 학교의 문이 다시 열렸다. §8교실과 교무실을 살펴보고, 잠긴 철문 너머의 불탄 별관으로 들어가라."));
    }

    private static void spawnEmptySeat(ServerLevel level, BlockPos pos, float yaw) {
        EmptySeatEntity entity = ModEntities.EMPTY_SEAT.create(level, EntitySpawnReason.TRIGGERED);
        if (entity == null) return;
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        entity.setPersistenceRequired();
        level.addFreshEntity(entity);
    }

    private static void spawnWatcher(ServerLevel level, BlockPos pos, float yaw) {
        HomeroomWatcherEntity entity = ModEntities.HOMEROOM_WATCHER.create(level, EntitySpawnReason.TRIGGERED);
        if (entity == null) return;
        entity.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        entity.setPersistenceRequired();
        level.addFreshEntity(entity);
    }

    private static boolean isFrontDoor(int x, int z, int y) {
        return z == 0 && x >= 18 && x <= 21 && y <= 3;
    }

    private static boolean isDoorOpening(int x) {
        return x == 5 || x == 13 || x == 20 || x == 27 || x == 34;
    }

    private static BlockState wallState(int x, int z, int y) {
        if (x > 27 && (x + z + y) % 4 == 0) return Blocks.BLACKSTONE.defaultBlockState();
        if ((x + z + y) % 17 == 0) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return (y < 3) ? Blocks.BRICKS.defaultBlockState() : Blocks.DYED_TERRACOTTA.white().defaultBlockState();
    }

    private static BlockPos at(BlockPos origin, Direction right, Direction forward, int x, double y, int z) {
        int dx = right.getStepX() * x + forward.getStepX() * z;
        int dz = right.getStepZ() * x + forward.getStepZ() * z;
        return origin.offset(dx, (int) Math.floor(y), dz);
    }

    private static void set(ServerLevel level, BlockPos origin, Direction right, Direction forward,
                            int x, int y, int z, BlockState state) {
        int dx = right.getStepX() * x + forward.getStepX() * z;
        int dz = right.getStepZ() * x + forward.getStepZ() * z;
        level.setBlock(origin.offset(dx, y, dz), state, 3);
    }

    private static void drop(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private SchoolMapBuilder() { }
}
