package kr.lastclass.story;

import kr.lastclass.ModEntities;
import kr.lastclass.ModBlocks;
import kr.lastclass.ModItems;
import kr.lastclass.ModSounds;
import kr.lastclass.entity.EmptySeatEntity;
import kr.lastclass.entity.HallwayChaserEntity;
import kr.lastclass.entity.HomeroomWatcherEntity;
import kr.lastclass.world.PostBellBuilder;
import kr.lastclass.world.SchoolMapBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Story flags for 404호: 꺼지지 않는 종소리. */
public final class StoryProgress {
    public static final String STARTED = "404_started";
    public static final String PHOTO = "404_relic_handkerchief";
    public static final String TEACHER = "404_relic_nameplate";
    public static final String FIRE = "404_relic_trophy";
    public static final String DIARY = "404_relic_diary";
    public static final String KEY = "404_relic_rooftop_key";
    public static final String BELL = "404_unused_bell_fragment";
    public static final String BELL_RUNG = "404_bell_rung";
    public static final String TAPE = "404_recording_heard";
    public static final String LETTER = "404_letter_found";
    public static final String LAST_PHOTO = "404_identity_photo";
    public static final String CHASE = "404_chase_started";
    public static final String ENDING = "404_loop_ending";
    public static final String MEMORY_PAST = "404_memory_past";

    private static final List<String> REQUIRED = List.of(PHOTO, TEACHER, FIRE, DIARY, KEY);
    private static final List<String> AFTER_BELL = List.of(TAPE, LETTER, LAST_PHOTO);

    public static boolean hasStarted(Player player) {
        return player.entityTags().contains(STARTED);
    }

    public static void begin(Player player) {
        if (hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§8[404호] §7출석부의 기록은 이미 시작되어 있다."));
            return;
        }
        player.addTag(STARTED);
        player.getInventory().add(new ItemStack(ModItems.FLASHLIGHT));
        player.getInventory().add(new ItemStack(ModItems.CRACKED_GLASSES));
        player.sendSystemMessage(Component.literal("§8[성림고등학교] §7의뢰 내용: 10년 전 화재의 원인을 확인하고 다섯 유품을 회수한다."));
        player.sendSystemMessage(Component.literal("§7현관문이 닫혔다. 휴대용 손전등을 켜고 1층 교무실부터 조사하자."));
        player.sendSystemMessage(Component.literal("§8벽의 그을음 자국은 모두 위층, 4층 옥상 통로를 향하고 있다."));
        player.sendSystemMessage(Component.literal("§7녹슨 열쇠는 4층 방화문에만 맞는다. 주변의 평범한 철창에는 반응하지 않는다."));
    }

    public static void recordKey(Player player) {
        if (player.entityTags().add(KEY)) {
            player.sendSystemMessage(Component.literal("§e유품 5/5: §f잠긴 옥상 열쇠"));
            player.sendSystemMessage(Component.literal("§8이 열쇠는 4층 옥상 방화문에만 맞는다."));
            showCount(player);
        }
    }

    public static void record(Player player, Level level, String tag, String title) {
        if (!hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§7먼저 의뢰를 시작해야 한다. 낡은 출석부를 사용하자."));
            return;
        }
        if (REQUIRED.contains(tag)) {
            if (player.entityTags().contains(tag)) {
                player.sendSystemMessage(Component.literal("§8이미 회수한 유품이다."));
                return;
            }
            player.addTag(tag);
            player.sendSystemMessage(Component.literal("§e유품 회수: §f" + title));
            if (PHOTO.equals(tag)) {
                player.sendSystemMessage(Component.literal("§7젖은 손수건의 자수에는 이름 대신 숫자 '404'가 남아 있다."));
            } else if (TEACHER.equals(tag)) {
                player.sendSystemMessage(Component.literal("§7녹아내린 명찰. 이름은 지워졌지만 뒷면에 '2학년 3반'이 눌어붙어 있다."));
            } else if (FIRE.equals(tag)) {
                player.sendSystemMessage(Component.literal("§7찌그러진 트로피 밑면: '장난은 여기서 끝내자.' 누군가 급히 긁어 쓴 흔적이다."));
            } else if (DIARY.equals(tag)) {
                player.sendSystemMessage(Component.literal("§7불탄 일기장: '그 애를 창고에 가둔 건 우리였다. 불은 장난처럼 시작됐다.'"));
            }
            showCount(player);
            return;
        }

        if (AFTER_BELL.contains(tag) && !player.entityTags().contains(BELL_RUNG)) {
            player.sendSystemMessage(Component.literal("§8종이 울린 뒤에야 읽을 수 있는 기록이다."));
            return;
        }
        if (!AFTER_BELL.contains(tag)) return;
        if (player.entityTags().contains(tag)) {
            player.sendSystemMessage(Component.literal("§8이미 확인한 기록이다."));
            return;
        }
        player.addTag(tag);
        if (TAPE.equals(tag)) {
            player.sendSystemMessage(Component.literal("§7[카세트 / 23:41] '2학년 3반에서 불이 났습니다! 모두 계단으로… 잠깐, 문이 왜 안 열려?'"));
            player.sendSystemMessage(Component.literal("§7'누가 밖에서 잠갔어? 옥상 문도 안 열려! 제발 문 좀 열어 줘!'"));
            player.sendSystemMessage(Component.literal("§8테이프 끝에서 네 목소리와 똑같은 숨소리가 들린다."));
            jumpScare(player, level);
        } else if (LETTER.equals(tag)) {
            player.sendSystemMessage(Component.literal("§7[조사 기록] 처음 의심받았던 학생은 방화를 저지르지 않았다."));
            player.sendSystemMessage(Component.literal("§7괴롭히던 무리가 겁을 주려고 종이에 불을 붙였고, 불길은 순식간에 번졌다."));
            player.sendSystemMessage(Component.literal("§8보고서 마지막 줄은 누군가의 이름만 검게 문질러 지워 놓았다."));
        } else if (LAST_PHOTO.equals(tag)) {
            String playerName = player.getName().getString();
            player.sendSystemMessage(Component.literal("§7[녹아내린 학생증] 사진은 알아볼 수 없지만 이름은 읽힌다."));
            player.sendSystemMessage(Component.literal("§f" + playerName + "§7 — 2학년 3반"));
            player.sendSystemMessage(Component.literal("§8사진 뒷면: '방화셔터와 옥상 문을 잠근 사람. 혼자 나간 사람.'"));
        }
        player.sendSystemMessage(Component.literal("§8되찾은 마지막 기록 §f" + afterBellCount(player) + "/" + AFTER_BELL.size()));
        if (afterBellCount(player) == AFTER_BELL.size()) startChase(player, level);
    }

    private static void showCount(Player player) {
        int count = count(player);
        player.sendSystemMessage(Component.literal("§7유품 진행 §f" + count + "/" + REQUIRED.size()));
        if (count == 1) player.sendSystemMessage(Component.literal("§8천장 위에서 느린 발걸음이 네 걸음에 맞춰 움직인다."));
        if (count == 3) player.sendSystemMessage(Component.literal("§8복도 끝 방송 스피커가 꺼진 채로 네 이름을 부른다."));
        if (count == REQUIRED.size()) {
            player.sendSystemMessage(Component.literal("§c다섯 유품을 모두 모았다. §74층 옥상 통로의 방화문을 열어라."));
        }
    }

    public static boolean hasAllClues(Player player) {
        return REQUIRED.stream().allMatch(player.entityTags()::contains);
    }

    public static int count(Player player) {
        return (int) REQUIRED.stream().filter(player.entityTags()::contains).count();
    }

    public static int totalClues() {
        return REQUIRED.size();
    }

    private static int afterBellCount(Player player) {
        return (int) AFTER_BELL.stream().filter(player.entityTags()::contains).count();
    }

    /** Swaps the built school set between the ruined present and its intact past. */
    public static void toggleMemoryLayer(Player player, ServerLevel level) {
        if (!hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§7먼저 낡은 출석부로 조사를 시작해야 한다."));
            return;
        }
        int ox = storedTag(player, "404_map_origin_x");
        int oy = storedTag(player, "404_map_origin_y");
        int oz = storedTag(player, "404_map_origin_z");
        int fx = storedTag(player, "404_map_fx");
        int fz = storedTag(player, "404_map_fz");
        int rx = storedTag(player, "404_map_rx");
        int rz = storedTag(player, "404_map_rz");
        if (ox == Integer.MIN_VALUE || oy == Integer.MIN_VALUE || oz == Integer.MIN_VALUE
                || (fx == 0 && fz == 0) || (rx == 0 && rz == 0)) {
            player.sendSystemMessage(Component.literal("§8기억의 좌표가 흐릿하다. 낡은 출석부로 학교를 먼저 불러와야 한다."));
            return;
        }

        boolean intoPast = !player.entityTags().contains(MEMORY_PAST);
        BlockPos origin = new BlockPos(ox, oy, oz);
        int changed = 0;
        for (int x = -14; x <= 70; x++) {
            for (int z = -16; z <= 62; z++) {
                for (int y = 0; y <= 27; y++) {
                    BlockPos pos = origin.offset(rx * x + fx * z, y, rz * x + fz * z);
                    BlockState state = level.getBlockState(pos);
                    BlockState replacement = intoPast ? pastState(state) : presentState(state);
                    if (replacement != null) {
                        level.setBlock(pos, replacement, 3);
                        changed++;
                    }
                }
            }
        }

        if (intoPast) {
            player.addTag(MEMORY_PAST);
            player.sendSystemMessage(Component.literal("§b기억의 층위: 10년 전 성림고등학교."));
            player.sendSystemMessage(Component.literal("§7불이 나기 전의 교실이 잠시 겹쳐 보인다. 누군가 복도 끝에서 너를 기다린다."));
        } else {
            player.entityTags().remove(MEMORY_PAST);
            player.sendSystemMessage(Component.literal("§8기억의 층위: 화재 이후의 폐교."));
            player.sendSystemMessage(Component.literal("§7벽의 그을음과 무너진 책상이 다시 모습을 드러낸다."));
        }
        level.sendParticles(intoPast ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.LARGE_SMOKE,
                player.getX(), player.getY() + 1.0D, player.getZ(), 36,
                0.75D, 0.9D, 0.75D, 0.025D);
        level.playSound(null, player.blockPosition(), ModSounds.WRONG_BELL,
                SoundSource.AMBIENT, 0.75F, intoPast ? 0.68F : 0.92F);
        player.sendSystemMessage(Component.literal("§8[기억 전환] §7학교의 흔적 " + changed + "곳이 바뀌었다."));
    }

    private static BlockState pastState(BlockState state) {
        if (state.is(ModBlocks.CHARRED_WALL)) return ModBlocks.SCHOOL_WALL.defaultBlockState();
        if (state.is(ModBlocks.SCHOOL_FLOOR)) return Blocks.SMOOTH_STONE.defaultBlockState();
        if (state.is(ModBlocks.CRACKED_FLOOR)) return Blocks.POLISHED_ANDESITE.defaultBlockState();
        if (state.is(ModBlocks.ASH_WEB)) return Blocks.COBWEB.defaultBlockState();
        if (state.is(ModBlocks.CLOUDY_WINDOW)) return Blocks.GLASS.defaultBlockState();
        if (state.is(ModBlocks.CLASS_DESK)) return Blocks.OAK_STAIRS.defaultBlockState();
        if (state.is(ModBlocks.DESK_TOP)) return Blocks.OAK_PRESSURE_PLATE.defaultBlockState();
        if (state.is(ModBlocks.ARCHIVE_SHELF)) return Blocks.BOOKSHELF.defaultBlockState();
        if (state.is(ModBlocks.BELL_STAND)) return Blocks.IRON_BLOCK.defaultBlockState();
        return null;
    }

    private static BlockState presentState(BlockState state) {
        if (state.is(ModBlocks.SCHOOL_WALL)) return ModBlocks.CHARRED_WALL.defaultBlockState();
        if (state.is(Blocks.SMOOTH_STONE)) return ModBlocks.SCHOOL_FLOOR.defaultBlockState();
        if (state.is(Blocks.POLISHED_ANDESITE)) return ModBlocks.CRACKED_FLOOR.defaultBlockState();
        if (state.is(Blocks.COBWEB)) return ModBlocks.ASH_WEB.defaultBlockState();
        if (state.is(Blocks.GLASS)) return ModBlocks.CLOUDY_WINDOW.defaultBlockState();
        if (state.is(Blocks.OAK_STAIRS)) return ModBlocks.CLASS_DESK.defaultBlockState();
        if (state.is(Blocks.OAK_PRESSURE_PLATE)) return ModBlocks.DESK_TOP.defaultBlockState();
        if (state.is(Blocks.BOOKSHELF)) return ModBlocks.ARCHIVE_SHELF.defaultBlockState();
        if (state.is(Blocks.IRON_BLOCK)) return ModBlocks.BELL_STAND.defaultBlockState();
        return null;
    }

    private static int storedTag(Player player, String key) {
        String prefix = key + "=";
        return player.entityTags().stream().filter(tag -> tag.startsWith(prefix)).findFirst()
                .map(tag -> {
                    try { return Integer.parseInt(tag.substring(prefix.length())); }
                    catch (NumberFormatException ignored) { return Integer.MIN_VALUE; }
                }).orElse(Integer.MIN_VALUE);
    }

    public static void ringBell(Player player, ServerLevel level, BlockPos bellPos) {
        if (!hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§7낡은 출석부로 의뢰를 시작해야 한다."));
            return;
        }
        if (player.entityTags().contains(BELL_RUNG)) {
            player.sendSystemMessage(Component.literal("§8종은 이미 울렸다. 방송실 뒤편 기록을 확인하자."));
            return;
        }
        if (!hasAllClues(player)) {
            player.sendSystemMessage(Component.literal("§8아직 종을 울릴 수 없다. 유품 " + count(player) + "/" + totalClues()));
            return;
        }
        player.addTag(BELL_RUNG);
        PostBellBuilder.build(level, bellPos, player);
        level.playSound(null, bellPos, ModSounds.WRONG_BELL, SoundSource.AMBIENT, 2.0F, 0.7F);
        level.playSound(null, bellPos, ModSounds.ASH_WIND, SoundSource.AMBIENT, 1.0F, 0.72F);
        player.sendSystemMessage(Component.literal("§8━━━━━━━━ §f404호: 꺼지지 않는 종소리 §8━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7종이 울리자 학교 전체의 시계가 같은 시각에 멈췄다."));
        player.sendSystemMessage(Component.literal("§7방송: '아직 한 명이 출석하지 않았습니다. 2학년 3반, 마지막 학생.'"));
        player.sendSystemMessage(Component.literal("§8계단 아래에서 불길이 역류한다. 지금부터 학교는 과거의 모습으로 겹쳐진다."));
        player.sendSystemMessage(Component.literal("§7방송실 카세트, 조사 기록, 녹아내린 학생증을 찾아라."));
    }

    private static void jumpScare(Player player, Level level) {
        if (!(level instanceof ServerLevel server)) return;
        Direction side = player.getDirection().getClockWise();
        BlockPos pos = player.blockPosition().relative(side, 2);
        EmptySeatEntity apparition = ModEntities.EMPTY_SEAT.create(server, EntitySpawnReason.TRIGGERED);
        if (apparition != null) {
            apparition.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            apparition.setYRot(player.getYRot() + 90.0F);
            apparition.setYHeadRot(player.getYRot() + 90.0F);
            apparition.setPersistenceRequired();
            server.addFreshEntity(apparition);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.1F, 1.8F);
        player.sendSystemMessage(Component.literal("§8[정전] §f방금 옆에 누군가 서 있었다."));
    }

    private static void startChase(Player player, Level level) {
        if (player.entityTags().contains(CHASE)) return;
        player.addTag(CHASE);
        if (level instanceof ServerLevel server) {
            BlockPos spawnPos = player.blockPosition().relative(player.getDirection().getOpposite(), 11);
            HallwayChaserEntity chaser = ModEntities.HALLWAY_CHASER.create(server, EntitySpawnReason.TRIGGERED);
            if (chaser != null) {
                chaser.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
                chaser.setYRot(player.getYRot()); chaser.setYHeadRot(player.getYRot());
                chaser.setPersistenceRequired();
                server.addFreshEntity(chaser);
            }
        }
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0D,
                    player.getZ(), 64, 1.6D, 1.0D, 1.6D, 0.035D);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.8D,
                    player.getZ(), 28, 1.2D, 0.7D, 1.2D, 0.015D);
        }
        level.playSound(null, player.blockPosition(), ModSounds.PANIC_HEARTBEAT, SoundSource.HOSTILE, 1.5F, 1.0F);
        level.playSound(null, player.blockPosition(), ModSounds.FIRE_CRACKLE, SoundSource.AMBIENT, 1.0F, 0.8F);
        player.sendSystemMessage(Component.literal("§c━━━━━━━━ §f추격 시작 §c━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7복도 끝 4층 옥상 통로까지 달려라. 뒤돌아보지 마라."));
    }

    public static void finish(Player player, Level level) {
        if (player.entityTags().contains(ENDING)) {
            player.sendSystemMessage(Component.literal("§8종은 다시 울리고, 모든 것이 처음으로 돌아간다."));
            return;
        }
        if (!player.entityTags().contains(CHASE) || afterBellCount(player) != AFTER_BELL.size()) {
            player.sendSystemMessage(Component.literal("§8아직 거울 앞에 설 수 없다. 마지막 기록을 모두 확인하라."));
            return;
        }
        player.addTag(ENDING);
        if (level instanceof ServerLevel server) {
            server.getEntitiesOfClass(HallwayChaserEntity.class, player.getBoundingBox().inflate(64.0D))
                    .forEach(entity -> entity.discard());
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.5F, 0.82F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0D,
                    player.getZ(), 96, 1.9D, 1.3D, 1.9D, 0.02D);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.7D,
                    player.getZ(), 64, 1.5D, 0.8D, 1.5D, 0.01D);
            summonStudentEchoes(server, player);
        }
        replaceFlashlightWithLighter(player);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 32, 0, false, false, false));
        player.sendSystemMessage(Component.literal("§8━━━━━━━━ §f거울 너머의 출석부 §8━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7거울 속 학생증의 이름은 네 이름과 같았다. 너는 취재자가 아니었다."));
        player.sendSystemMessage(Component.literal("§7불장난을 시작한 무리 중 한 명. 문을 잠그고 혼자 빠져나간 사람."));
        player.sendSystemMessage(Component.literal("§8검은 형체들이 다가온다. 공격은 멈췄다. 그을음 아래에서 교복과 학생들의 얼굴이 드러난다."));
        player.sendSystemMessage(Component.literal("§7그들은 너를 잡으려던 것이 아니었다. 닫힌 문을 열어 달라고 손을 뻗고 있었다."));
        player.sendSystemMessage(Component.literal("§f학생들: §7'문 열어줘, " + player.getName().getString() + ". 우리도 나가고 싶어.'"));
        player.sendSystemMessage(Component.literal("§8손전등의 불빛이 꺼진다. 손에 남은 것은 작은 라이터 하나뿐이다."));
        player.sendSystemMessage(Component.literal("§c새드엔딩: 404호 §7— 종은 꺼지지 않았고, 출석은 끝나지 않았다."));
        player.sendSystemMessage(Component.literal("§8눈을 뜨자 1층 현관이다. 정문은 다시 닫혀 있다. 운동장에는 네 발자국만 남아 있다."));
        int sx = storedStart(player, "x"), sy = storedStart(player, "y"), sz = storedStart(player, "z");
        if (sx != Integer.MIN_VALUE && sy != Integer.MIN_VALUE && sz != Integer.MIN_VALUE) {
            player.teleportTo(sx + 0.5D, sy, sz + 0.5D);
        }
        player.sendSystemMessage(Component.literal("§8━━━━━━━━ §7다시, 첫 번째 밤 §8━━━━━━━━"));
        if (level instanceof ServerLevel server) resetToFirstNight(player, server);
    }

    /** Rebuilds the same school set and clears story flags so the ending is a real loop. */
    private static void resetToFirstNight(Player player, ServerLevel server) {
        int ox = storedTag(player, "404_map_origin_x");
        int oy = storedTag(player, "404_map_origin_y");
        int oz = storedTag(player, "404_map_origin_z");
        int fx = storedTag(player, "404_map_fx");
        int fz = storedTag(player, "404_map_fz");
        int rx = storedTag(player, "404_map_rx");
        int rz = storedTag(player, "404_map_rz");

        if (player.entityTags().contains(MEMORY_PAST)) toggleMemoryLayer(player, server);
        if (ox != Integer.MIN_VALUE && oy != Integer.MIN_VALUE && oz != Integer.MIN_VALUE
                && fx != Integer.MIN_VALUE && fz != Integer.MIN_VALUE
                && rx != Integer.MIN_VALUE && rz != Integer.MIN_VALUE) {
            float yaw = fx > 0 ? -90.0F : fx < 0 ? 90.0F : fz < 0 ? 180.0F : 0.0F;
            player.setYRot(yaw);
            BlockPos origin = new BlockPos(ox, oy, oz);
            BlockPos bellMarker = origin.offset(rx * 28 + fx * 22, 23, rz * 28 + fz * 22);
            server.setBlock(bellMarker, Blocks.AIR.defaultBlockState(), 3);
        }

        player.entityTags().removeAll(List.of(STARTED, PHOTO, TEACHER, FIRE, DIARY, KEY, BELL,
                BELL_RUNG, TAPE, LETTER, LAST_PHOTO, CHASE, ENDING, MEMORY_PAST));
        var cleanup = player.getBoundingBox().inflate(100.0D, 50.0D, 100.0D);
        server.getEntitiesOfClass(HallwayChaserEntity.class, cleanup).forEach(entity -> entity.discard());
        server.getEntitiesOfClass(EmptySeatEntity.class, cleanup).forEach(entity -> entity.discard());
        server.getEntitiesOfClass(HomeroomWatcherEntity.class, cleanup).forEach(entity -> entity.discard());
        server.getEntitiesOfClass(ItemEntity.class, cleanup).forEach(entity -> entity.discard());
        if (ox != Integer.MIN_VALUE && oy != Integer.MIN_VALUE && oz != Integer.MIN_VALUE) {
            SchoolMapBuilder.build(server, new BlockPos(ox, oy, oz), player);
        }
        begin(player);
    }

    private static void summonStudentEchoes(ServerLevel server, Player player) {
        Direction right = player.getDirection().getClockWise();
        for (int i = -1; i <= 1; i++) {
            BlockPos pos = player.blockPosition().relative(player.getDirection(), 3)
                    .relative(right, i * 2);
            HomeroomWatcherEntity student = ModEntities.HOMEROOM_WATCHER.create(server, EntitySpawnReason.TRIGGERED);
            if (student == null) continue;
            student.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            student.setYRot(player.getYRot() + 180.0F);
            student.setYHeadRot(player.getYRot() + 180.0F);
            student.setNoAi(true);
            student.setPersistenceRequired();
            server.addFreshEntity(student);
        }
    }

    private static void replaceFlashlightWithLighter(Player player) {
        boolean replaced = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModItems.FLASHLIGHT)) {
                player.getInventory().setItem(slot, new ItemStack(ModItems.LIGHTER));
                replaced = true;
                break;
            }
        }
        if (!replaced) player.getInventory().add(new ItemStack(ModItems.LIGHTER));
    }

    private static int storedStart(Player player, String axis) {
        String prefix = "404_start_" + axis + "=";
        return player.entityTags().stream().filter(tag -> tag.startsWith(prefix)).findFirst()
                .map(tag -> {
                    try { return Integer.parseInt(tag.substring(prefix.length())); }
                    catch (NumberFormatException ignored) { return Integer.MIN_VALUE; }
                }).orElse(Integer.MIN_VALUE);
    }

    private StoryProgress() { }
}
