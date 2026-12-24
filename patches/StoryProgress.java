package kr.lastclass.story;

import kr.lastclass.ModEntities;
import kr.lastclass.entity.EmptySeatEntity;
import kr.lastclass.entity.HallwayChaserEntity;
import kr.lastclass.world.PostBellBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/** Per-player story flags and the extended second half of the campaign. */
public final class StoryProgress {
    public static final String STARTED = "lastclass_started";
    public static final String PHOTO = "lastclass_clue_photo";
    public static final String TEACHER = "lastclass_clue_teacher";
    public static final String FIRE = "lastclass_clue_fire";
    public static final String BELL = "lastclass_clue_bell";
    public static final String KEY = "lastclass_clue_key";
    public static final String BELL_RUNG = "lastclass_bell_rung";
    public static final String TAPE = "lastclass_after_tape";
    public static final String DIARY = "lastclass_after_diary";
    public static final String LETTER = "lastclass_after_letter";
    public static final String LAST_PHOTO = "lastclass_after_photo";
    public static final String CHASE = "lastclass_chase_started";
    public static final String ENDING = "lastclass_sad_ending";

    private static final List<String> REQUIRED = List.of(PHOTO, TEACHER, FIRE);
    private static final List<String> AFTER_BELL = List.of(TAPE, DIARY, LETTER, LAST_PHOTO);

    public static boolean hasStarted(Player player) {
        return player.entityTags().contains(STARTED);
    }

    public static void begin(Player player) {
        if (hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§8[잔화] §7출석부의 기록은 이미 시작되었다. 학교 안내도를 확인하자."));
            return;
        }
        player.addTag(STARTED);
        player.sendSystemMessage(Component.literal("§8[잔화] §f새봄중학교 2학년 6반."));
        player.sendSystemMessage(Component.literal("§7사진, 교무실 메모, 화재 기록을 찾아 학교가 감춘 일을 맞춰 보자."));
        player.sendSystemMessage(Component.literal("§8복도에서 누가 네 이름을 부르더라도, 먼저 모습을 확인하지 마라."));
        player.sendSystemMessage(Component.literal("§7녹슨 열쇠고리는 불탄 별관의 모드 전용 잠금장치에 사용한다."));
    }

    public static void recordKey(Player player) {
        if (player.entityTags().add(KEY)) {
            player.sendSystemMessage(Component.literal("§e[기록] §f열쇠고리가 출석부에 표시되었다."));
        }
    }

    public static void record(Player player, Level level, String tag, String title) {
        if (!hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§7먼저 낡은 출석부를 사용해 학교의 기억을 깨워야 한다."));
            return;
        }
        if (KEY.equals(tag)) {
            recordKey(player);
            return;
        }
        if (AFTER_BELL.contains(tag) && !player.entityTags().contains(BELL_RUNG)) {
            player.sendSystemMessage(Component.literal("§8이 기록은 아직 읽히지 않는다. 중앙 복도의 종을 먼저 울려야 한다."));
            return;
        }
        if (player.entityTags().contains(tag)) {
            player.sendSystemMessage(Component.literal("§7이미 읽은 기록이다."));
            return;
        }

        player.addTag(tag);
        player.sendSystemMessage(Component.literal("§b기억 복원: §f" + title));
        if (REQUIRED.contains(tag)) {
            int found = count(player);
            player.sendSystemMessage(Component.literal("§7기억 복원 §f" + found + "/" + totalClues()));
            if (found == 1) {
                player.sendSystemMessage(Component.literal("§8어딘가에서 책상 다리가 바닥을 긁는 소리가 났다."));
            } else if (found == 2) {
                player.sendSystemMessage(Component.literal("§8복도 끝에서 종이 한 장 넘어가는 소리가 들렸다."));
            } else if (found == totalClues()) {
                player.sendSystemMessage(Component.literal("§e세 기록이 이어졌다. §8하지만 사진에는 한 사람의 자리가 비어 있다."));
            }
            return;
        }

        if (BELL.equals(tag)) {
            player.sendSystemMessage(Component.literal("§8종 조각 안쪽에는 '마지막 종례가 끝나기 전에 이름을 불러 줘'라고 새겨져 있다."));
            player.sendSystemMessage(Component.literal("§7종 조각은 엔딩 열쇠가 아니다. 중앙 복도의 종 앞에서 다음 장을 열어라."));
            return;
        }

        if (TAPE.equals(tag)) {
            player.sendSystemMessage(Component.literal("§7녹음 01 — '서윤아, 방송실 마이크 테스트 중이야. 들리면 창가 쪽 책상을 두 번 두드려.'"));
            player.sendSystemMessage(Component.literal("§7녹음 02 — '오늘 종례 끝나면 운동장 뒤에서 만나자. 우리 여섯 명 다 모이는 거야.'"));
            player.sendSystemMessage(Component.literal("§8마지막에는 녹음되지 않은 숨소리와, 마이크에 아주 가까운 종소리만 남아 있다."));
        } else if (DIARY.equals(tag)) {
            player.sendSystemMessage(Component.literal("§7일기 — '사진을 다시 세어 봤다. 우리는 다섯 명이 아니라 여섯 명이었다.'"));
            player.sendSystemMessage(Component.literal("§7'서윤이는 늘 창가에서 내 자리를 맡아 줬다. 그런데 오늘은 아무도 그 이름을 기억하지 못했다.'"));
            player.sendSystemMessage(Component.literal("§8바로 등 뒤에서 의자가 끌리는 소리가 났다."));
            jumpScare(player, level);
        } else if (LETTER.equals(tag)) {
            player.sendSystemMessage(Component.literal("§7편지 — '얘들아, 나는 괜찮아. 너희가 나를 잊어도 탓하지 않을게.'"));
            player.sendSystemMessage(Component.literal("§7'다만 우리 마지막 종례 약속은 기억해 줘. 아무도 없는 교실에서라도 내 이름을 불러 줘.'"));
            player.sendSystemMessage(Component.literal("§8편지 뒷면에는 교실 번호가 적혀 있다. 2학년 6반."));
        } else if (LAST_PHOTO.equals(tag)) {
            player.sendSystemMessage(Component.literal("§7사진 뒷면 — '이제야 모두 같은 사진 안에 있네. 늦게 와서 미안해.'"));
            player.sendSystemMessage(Component.literal("§8멀리서 발소리가 들린다. 이번에는 네가 움직이기 전에 발소리가 먼저 멈췄다."));
        }

        int foundAfter = afterBellCount(player);
        player.sendSystemMessage(Component.literal("§8되찾은 뒷면의 기록 §f" + foundAfter + "/" + AFTER_BELL.size()));
        if (foundAfter == AFTER_BELL.size()) startChase(player, level);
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

    public static void ringBell(Player player, ServerLevel level, BlockPos bellPos) {
        if (!hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§7낡은 출석부의 기록부터 시작해야 한다."));
            return;
        }
        if (player.entityTags().contains(BELL_RUNG)) {
            player.sendSystemMessage(Component.literal("§8종은 이미 울렸다. 불이 켜진 뒤편 복도로 가자."));
            return;
        }
        if (!hasAllClues(player) || !player.entityTags().contains(KEY)
                || !player.entityTags().contains(BELL)) {
            player.sendSystemMessage(Component.literal("§8종은 아직 울릴 때가 아니다."));
            player.sendSystemMessage(Component.literal("§7기억 " + count(player) + "/" + totalClues()
                    + " · 열쇠고리 사용 " + (player.entityTags().contains(KEY) ? "완료" : "미완료")
                    + " · 종 조각 " + (player.entityTags().contains(BELL) ? "확인" : "미확인")));
            return;
        }

        player.addTag(BELL_RUNG);
        PostBellBuilder.build(level, bellPos, player);
        level.playSound(null, bellPos, SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.8F, 0.42F);
        level.playSound(null, bellPos, SoundEvents.AMBIENT_CAVE, SoundSource.AMBIENT, 1.0F, 0.55F);
        player.sendSystemMessage(Component.literal("§8━━━━━━━━ §f마지막 종례 · 두 번째 장 §8━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7종이 울렸다. 하지만 소리는 운동장으로 퍼지지 않았다."));
        player.sendSystemMessage(Component.literal("§7소리는 벽 안쪽으로, 아주 오래된 복도 안쪽으로 빨려 들어갔다."));
        player.sendSystemMessage(Component.literal("§8교실의 시계가 동시에 멈췄다. 초침은 모두 같은 숫자를 가리킨다."));
        player.sendSystemMessage(Component.literal("§f담임의 목소리: §7'아직 한 명이 출석하지 않았습니다.'"));
        player.sendSystemMessage(Component.literal("§7복도 뒤편 벽에 문이 생겼다. 벽돌 틈새로 희미한 불빛이 새어 나온다."));
        player.sendSystemMessage(Component.literal("§8그곳에는 오래된 방송실과 기록 보관실이 있다. 종례가 끝나기 전까지 네 기록을 되찾아라."));
        player.sendSystemMessage(Component.literal("§7어디선가 작은 목소리가 들린다. '이번에는 잊지 말아 줘.'"));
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
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.0F, 1.7F);
        player.sendSystemMessage(Component.literal("§8[발소리] §f방금, 네 옆에 누군가 앉았다."));
    }

    private static void startChase(Player player, Level level) {
        if (player.entityTags().contains(CHASE)) return;
        player.addTag(CHASE);
        if (level instanceof ServerLevel server) {
            Direction behind = player.getDirection().getOpposite();
            BlockPos spawnPos = player.blockPosition().relative(behind, 9);
            HallwayChaserEntity chaser = ModEntities.HALLWAY_CHASER.create(server, EntitySpawnReason.TRIGGERED);
            if (chaser != null) {
                chaser.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
                chaser.setYRot(player.getYRot());
                chaser.setYHeadRot(player.getYRot());
                chaser.setPersistenceRequired();
                server.addFreshEntity(chaser);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.7F, 0.28F);
        player.sendSystemMessage(Component.literal("§c━━━━━━━━ §f추격 시작 §c━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7복도 끝의 마지막 책상까지 달려라. 마지막 책상 앞에서 빈손으로 우클릭하면 종례가 시작된다."));
    }

    public static void finish(Player player, Level level) {
        if (player.entityTags().contains(ENDING)) {
            player.sendSystemMessage(Component.literal("§8출석부의 마지막 장은 더 이상 넘겨지지 않는다."));
            return;
        }
        if (!player.entityTags().contains(CHASE) || afterBellCount(player) != AFTER_BELL.size()) {
            player.sendSystemMessage(Component.literal("§8아직 마지막 자리에 앉을 수 없다. 뒤편 기록을 모두 되찾아야 한다."));
            return;
        }

        player.addTag(ENDING);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.4F, 0.62F);
        player.sendSystemMessage(Component.literal("§8━━━━━━━━ §f마지막 종례 · 마지막 장 §8━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7교실 안에는 낡은 책상 여섯 개가 놓여 있다. 창가 자리는 비어 있지 않았다."));
        player.sendSystemMessage(Component.literal("§f강서윤: §7'다들 왔구나. 이번에는 약속을 지켜 줬네.'"));
        player.sendSystemMessage(Component.literal("§7그 아이의 목소리는 반가웠지만, 창문 너머 운동장에는 아무도 없었다."));
        player.sendSystemMessage(Component.literal("§8사진 속 친구들은 모두 자라 있었고, 교실의 달력은 그날에서 한 장도 넘어가지 않았다."));
        player.sendSystemMessage(Component.literal("§7서윤은 화재 당일 모두가 대피한 뒤 전학을 갔다. 누구도 다치지 않았지만, 혼란 속에서 마지막 약속은 잊혔다."));
        player.sendSystemMessage(Component.literal("§7서윤은 여러 번 편지를 보냈다. 답장은 오지 않았다. 시간이 흐르며 이름을 기억하는 사람도 사라졌다."));
        player.sendSystemMessage(Component.literal("§f강서윤: §7'나를 데리러 와 달라고 한 건 아니야. 그냥, 우리가 함께 있었다는 걸 기억해 줘.'"));
        player.sendSystemMessage(Component.literal("§8교실 불이 하나씩 꺼진다. 서윤의 자리는 마지막까지 밝게 남아 있다."));
        player.sendSystemMessage(Component.literal("§7출석부 마지막 줄에 이름이 돌아왔다. 강서윤 — 결석."));
        player.sendSystemMessage(Component.literal("§7문을 열자 새벽의 폐교가 나타났다. 운동장에는 오래된 단체 사진 한 장만 남아 있었다."));
        player.sendSystemMessage(Component.literal("§f'다음 종례에는 꼭 만나자.' §8그 약속은 이제 사진 속에서만 이어진다."));
        player.sendSystemMessage(Component.literal("§c새드엔딩: 남겨진 이름 §7— 서윤을 기억했지만, 지나간 시간은 되돌릴 수 없었다."));
    }

    private StoryProgress() { }
}
