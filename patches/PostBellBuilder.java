package kr.lastclass.world;

import kr.lastclass.ModBlocks;
import kr.lastclass.ModEntities;
import kr.lastclass.ModItems;
import kr.lastclass.entity.EmptySeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Builds the hidden post-bell wing entirely from Last Class blocks. */
public final class PostBellBuilder {
    public static void build(ServerLevel level, BlockPos bellPos, Player player) {
        Direction forward = player.getDirection().getOpposite();
        Direction right = forward.getClockWise();
        BlockPos origin = bellPos.relative(forward, 3).relative(right, -7).below();

        for (int x = 0; x < 15; x++) {
            for (int z = 0; z < 28; z++) {
                set(level, origin, right, forward, x, 0, z,
                        ((x + z) % 6 == 0) ? ModBlocks.CRACKED_FLOOR.defaultBlockState()
                                : ModBlocks.SCHOOL_FLOOR.defaultBlockState());
                for (int y = 1; y <= 5; y++) {
                    boolean outer = x == 0 || x == 14 || z == 27;
                    if (outer) {
                        set(level, origin, right, forward, x, y, z,
                                (x > 10 || (x + z) % 5 == 0)
                                        ? ModBlocks.CHARRED_WALL.defaultBlockState()
                                        : ModBlocks.SCHOOL_WALL.defaultBlockState());
                    }
                }
                if (z % 2 == 0 && x > 0 && x < 14 && (x + z) % 7 == 0) {
                    set(level, origin, right, forward, x, 6, z, ModBlocks.SCHOOL_CEILING.defaultBlockState());
                }
            }
        }

        // Entry opening and the narrow corridor into the old broadcast room.
        for (int x = 6; x <= 8; x++) {
            for (int y = 1; y <= 4; y++) set(level, origin, right, forward, x, y, 0, Blocks.AIR.defaultBlockState());
        }

        // Three interior partitions form the archive, broadcast room and final classroom.
        for (int x = 1; x <= 13; x++) {
            for (int y = 1; y <= 4; y++) {
                if (x < 6 || x > 8) {
                    set(level, origin, right, forward, x, y, 8, ModBlocks.SCHOOL_WALL.defaultBlockState());
                    set(level, origin, right, forward, x, y, 16, ModBlocks.CHARRED_WALL.defaultBlockState());
                }
            }
        }
        for (int x = 1; x <= 13; x++) {
            if (x < 6 || x > 8) {
                set(level, origin, right, forward, x, 1, 23, ModBlocks.SCHOOL_WALL.defaultBlockState());
                set(level, origin, right, forward, x, 2, 23, ModBlocks.SCHOOL_WALL.defaultBlockState());
            }
        }

        // Room dressing is also built from the mod's own block set.
        for (int y = 1; y <= 3; y++) {
            set(level, origin, right, forward, 2, y, 5, ModBlocks.ARCHIVE_SHELF.defaultBlockState());
            set(level, origin, right, forward, 12, y, 5, ModBlocks.ARCHIVE_SHELF.defaultBlockState());
            set(level, origin, right, forward, 2, y, 13, ModBlocks.ARCHIVE_SHELF.defaultBlockState());
            set(level, origin, right, forward, 12, y, 13, ModBlocks.ARCHIVE_SHELF.defaultBlockState());
        }
        set(level, origin, right, forward, 5, 1, 20, ModBlocks.CLASS_DESK.defaultBlockState());
        set(level, origin, right, forward, 5, 2, 20, ModBlocks.DESK_TOP.defaultBlockState());
        set(level, origin, right, forward, 9, 1, 20, ModBlocks.CLASS_DESK.defaultBlockState());
        set(level, origin, right, forward, 9, 2, 20, ModBlocks.DESK_TOP.defaultBlockState());
        set(level, origin, right, forward, 7, 1, 25, ModBlocks.FINAL_SEAT.defaultBlockState());

        drop(level, at(origin, right, forward, 3, 1.1D, 4), new ItemStack(ModItems.VOICE_CASSETTE));
        drop(level, at(origin, right, forward, 11, 1.1D, 11), new ItemStack(ModItems.STUDENT_DIARY));
        drop(level, at(origin, right, forward, 3, 1.1D, 19), new ItemStack(ModItems.REPLY_LETTER));
        drop(level, at(origin, right, forward, 11, 1.1D, 21), new ItemStack(ModItems.LAST_PHOTO));

        EmptySeatEntity shadow = ModEntities.EMPTY_SEAT.create(level, EntitySpawnReason.TRIGGERED);
        if (shadow != null) {
            BlockPos pos = at(origin, right, forward, 7, 1.0D, 15);
            shadow.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            shadow.setYRot(180.0F);
            shadow.setYHeadRot(180.0F);
            shadow.setPersistenceRequired();
            level.addFreshEntity(shadow);
        }

        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§8[잔화] §7뒤편 방송실의 문이 열렸다. 네 개의 기록물을 읽고 마지막 교실을 찾아라."));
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

    private PostBellBuilder() { }
}
