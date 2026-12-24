#!/usr/bin/env python3
"""Generate original pixel-art textures and non-cube block models for 404호."""
import json, random, struct, zlib
from pathlib import Path

ROOT = Path("mod/src/main/resources/assets/lastclass")
TEX = ROOT / "textures" / "block"
(ROOT / "textures" / "entity").mkdir(parents=True, exist_ok=True)
(ROOT / "lang").mkdir(parents=True, exist_ok=True)
MODELS = ROOT / "models" / "block"
ITEMS = ROOT / "models" / "item"
BLOCKSTATES = ROOT / "blockstates"
for p in (TEX, MODELS, ITEMS, BLOCKSTATES, ROOT / "items", ROOT / "textures" / "entity", ROOT / "lang"):
    p.mkdir(parents=True, exist_ok=True)

def png(path, pixels):
    h, w = len(pixels), len(pixels[0])
    channels = len(pixels[0][0])
    color_type = 6 if channels == 4 else 2
    raw = b"".join(b"\0" + bytes(c for px in row for c in px) for row in pixels)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">2I5B", w, h, 8, color_type, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)

def texture(name, base, accents, mode):
    rng = random.Random(name)
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            c = list(base)
            n = rng.random()
            if mode == "plaster":
                if n < .18: c = list(accents[0])
                if (x + y * 2) % 13 == 0 or (x * 3 + y) % 19 == 0: c = list(accents[1])
            elif mode == "ash":
                if n < .24: c = list(accents[0])
                if n > .92: c = list(accents[1])
                if (x * 5 + y * 7) % 23 == 0: c = list(accents[1])
            elif mode == "wood":
                if y % 4 == 0 or (x + y) % 11 == 0: c = list(accents[0])
                if n < .08: c = list(accents[1])
            elif mode == "metal":
                if x in (2, 3, 12, 13) or y in (3, 12): c = list(accents[0])
                if n < .12: c = list(accents[1])
            elif mode == "tile":
                if x % 8 == 0 or y % 8 == 0: c = list(accents[0])
                if n < .07: c = list(accents[1])
            elif mode == "chalk":
                if n < .14: c = list(accents[0])
                if (x + 2*y) % 17 == 0: c = list(accents[1])
            row.append(tuple(c))
        px.append(row)
    png(TEX / f"{name}.png", px)

texture("ash_floor", (54,52,49), [(80,75,68),(29,28,27)], "tile")
texture("cracked_tile", (68,66,61), [(38,37,35),(105,91,77)], "plaster")
texture("peeling_plaster", (91,87,78), [(46,45,43),(125,111,91)], "plaster")
texture("charred_concrete", (30,29,28), [(64,47,39),(133,64,35)], "ash")
texture("soot_ceiling", (39,39,38), [(24,24,23),(74,62,52)], "ash")
texture("rusted_metal", (66,43,33), [(118,71,43),(28,29,28)], "metal")
texture("smoky_glass", (65,75,75), [(38,47,48),(113,104,91)], "plaster")
texture("desk_rotten", (63,45,34), [(105,73,47),(25,25,24)], "wood")
texture("shelf_rotten", (49,37,30), [(91,61,40),(24,23,22)], "wood")
texture("bell_bronze", (88,68,42), [(147,113,61),(34,29,25)], "metal")
texture("seat_fabric", (41,42,40), [(92,31,25),(19,20,20)], "ash")
texture("chalkboard", (27,43,39), [(67,77,67),(12,18,17)], "chalk")
texture("burnt_paper", (103,76,48), [(40,31,26),(170,121,62)], "ash")
texture("ember_ash", (35,30,27), [(138,57,26),(231,112,36)], "ash")

texture("past_floor_tile", (137,128,109), [(176,165,143),(102,96,85)], "tile")
texture("past_wall_plaster", (184,174,151), [(218,209,187),(144,134,112)], "plaster")
texture("past_window_glass", (91,132,142), [(137,168,173),(61,94,104)], "plaster")
texture("past_desk_wood", (112,78,48), [(158,117,73),(77,54,39)], "wood")
texture("past_shelf_wood", (96,65,42), [(141,99,61),(63,43,32)], "wood")
texture("past_bell_brass", (157,125,62), [(205,173,93),(92,71,39)], "metal")

def face(tex):
    return {"texture": f"#{tex}"}

def cube_model(name, side, top=None, bottom=None):
    top = top or side
    bottom = bottom or side
    model = {
      "textures": {"side": f"lastclass:block/{side}", "top": f"lastclass:block/{top}", "bottom": f"lastclass:block/{bottom}"},
      "elements": [{"from":[0,0,0],"to":[16,16,16],"faces":{
        "north":{"texture":"#side"},"south":{"texture":"#side"},"east":{"texture":"#side"},"west":{"texture":"#side"},
        "up":{"texture":"#top"},"down":{"texture":"#bottom"}
      }}]
    }
    (MODELS / f"{name}.json").write_text(json.dumps(model, indent=2), encoding="utf-8")

def element(a,b,tex,faces=None):
    f = faces or ["north","south","east","west","up","down"]
    return {"from":a,"to":b,"faces":{side:{"texture":f"#{tex}"} for side in f}}

def custom_model(name, textures, elements):
    model={"textures":{k:f"lastclass:block/{v}" for k,v in textures.items()},"elements":elements}
    (MODELS / f"{name}.json").write_text(json.dumps(model,indent=2),encoding="utf-8")

cube_model("school_floor","ash_floor","cracked_tile")
cube_model("cracked_floor","cracked_tile")
cube_model("school_wall","peeling_plaster")
cube_model("school_ceiling","soot_ceiling")
cube_model("charred_wall","charred_concrete")
cube_model("cloudy_window","smoky_glass")
custom_model("ash_web",{"ash":"ember_ash"},[element([0,0,0],[16,16,16],"ash")])
custom_model("class_desk",{"wood":"desk_rotten"},[
 element([2,11,2],[14,13,14],"wood"),
 element([3,0,3],[5,11,5],"wood"), element([11,0,3],[13,11,5],"wood"),
 element([3,0,11],[5,11,13],"wood"), element([11,0,11],[13,11,13],"wood")])
custom_model("desk_top",{"wood":"desk_rotten"},[element([0,0,0],[16,3,16],"wood")])
custom_model("archive_shelf",{"wood":"shelf_rotten"},[
 element([1,0,2],[3,16,14],"wood"),element([13,0,2],[15,16,14],"wood"),
 element([3,1,2],[13,3,14],"wood"),element([3,7,2],[13,9,14],"wood"),
 element([3,13,2],[13,15,14],"wood")])
custom_model("bell_stand",{"metal":"rusted_metal"},[
 element([4,0,4],[12,2,12],"metal"),element([6,2,6],[10,13,10],"metal"),
 element([3,13,3],[13,15,13],"metal")])
custom_model("sealed_gate",{"metal":"rusted_metal"},[
 element([1,0,1],[3,16,15],"metal"),element([13,0,1],[15,16,15],"metal"),
 element([3,1,1],[13,3,15],"metal"),element([3,13,1],[13,15,15],"metal"),
 *[element([x,3,2],[x+1,13,14],"metal") for x in (5,8,11)]])
custom_model("last_bell",{"bell":"bell_bronze"},[
 element([5,11,5],[11,15,11],"bell"),element([4,6,4],[12,12,12],"bell"),
 element([6,3,6],[10,7,10],"bell"),element([7,1,7],[9,4,9],"bell")])
custom_model("final_seat",{"fabric":"seat_fabric","wood":"desk_rotten"},[
 element([2,0,3],[4,8,5],"wood"),element([12,0,3],[14,8,5],"wood"),
 element([2,0,11],[4,8,13],"wood"),element([12,0,11],[14,8,13],"wood"),
 element([2,7,3],[14,9,13],"fabric"),element([2,9,11],[14,16,13],"fabric")])

cube_model("past_floor","past_floor_tile")
cube_model("past_cracked_floor","past_floor_tile")
cube_model("past_wall","past_wall_plaster")
cube_model("past_window","past_window_glass")
custom_model("past_desk",{"wood":"past_desk_wood"},[
 element([2,11,2],[14,13,14],"wood"),
 element([3,0,3],[5,11,5],"wood"), element([11,0,3],[13,11,5],"wood"),
 element([3,0,11],[5,11,13],"wood"), element([11,0,11],[13,11,13],"wood")])
custom_model("past_desk_top",{"wood":"past_desk_wood"},[
 element([0,0,0],[16,3,16],"wood")])
custom_model("past_shelf",{"wood":"past_shelf_wood"},[
 element([1,0,2],[3,16,14],"wood"),element([13,0,2],[15,16,14],"wood"),
 element([3,1,2],[13,3,14],"wood"),element([3,7,2],[13,9,14],"wood"),
 element([3,13,2],[13,15,14],"wood")])
custom_model("past_bell_stand",{"metal":"past_bell_brass"},[
 element([4,0,4],[12,2,12],"metal"),element([6,2,6],[10,13,10],"metal"),
 element([3,13,3],[13,15,13],"metal")])

names=["school_floor","cracked_floor","school_wall","school_ceiling","charred_wall","ash_web","cloudy_window","class_desk","desk_top","archive_shelf","bell_stand","sealed_gate","last_bell","final_seat","past_floor","past_cracked_floor","past_wall","past_window","past_desk","past_desk_top","past_shelf","past_bell_stand"]
for name in names:
    (BLOCKSTATES/f"{name}.json").write_text(json.dumps({"variants":{"":{"model":f"lastclass:block/{name}"}}},indent=2),encoding="utf-8")
    (ITEMS/f"{name}.json").write_text(json.dumps({"parent":f"lastclass:block/{name}"},indent=2),encoding="utf-8")
    (ROOT/"items"/f"{name}.json").write_text(json.dumps({"model":{"type":"minecraft:model","model":f"lastclass:block/{name}"}},indent=2),encoding="utf-8")

# Original 64x64 soot-wraith skin atlas for the tall humanoid pursuer.
skin=[[ (18,17,18) for _ in range(64)] for _ in range(64)]
rng=random.Random(404)
for y in range(64):
  for x in range(64):
    n=rng.random()
    if n<.14: skin[y][x]=(49,43,40)
    if n<.035: skin[y][x]=(112,42,25)
# Mask-like head area and two ember eye slits.
for y in range(8,16):
  for x in range(8,16):
    skin[y][x]=(10,10,11) if y<14 else (38,28,25)
for x in range(9,11): skin[11][x]=(204,76,35)
for x in range(13,15): skin[11][x]=(204,76,35)
# torso front: scorched vertical seams and ash streaks
for y in range(20,32):
  for x in range(20,28):
    skin[y][x]=(27,25,25) if (x+y)%4 else (83,49,37)
    if x in (22,25) and y%3==0: skin[y][x]=(154,64,33)
# limbs: long uneven silhouettes
for y in range(20,44):
  for x in list(range(44,48))+list(range(48,52)):
    if rng.random()<.7: skin[y][x]=(22,21,22)
for y in range(32,52):
  for x in range(4,8):
    if rng.random()<.75: skin[y][x]=(29,25,25)
# subtle ember cracks across the skin
for _ in range(65):
  x=rng.randrange(64); y=rng.randrange(64)
  skin[y][x]=(130,53,29)
png(ROOT/"textures"/"entity"/"ash_chaser.png",skin)

lang_path=ROOT/"lang"/"ko_kr.json"
lang=json.loads(lang_path.read_text(encoding="utf-8")) if lang_path.exists() else {}
lang.update({
 "block.lastclass.school_floor":"재가 내려앉은 복도 타일",
 "block.lastclass.cracked_floor":"금이 간 바닥 타일",
 "block.lastclass.school_wall":"벗겨진 석회 벽",
 "block.lastclass.school_ceiling":"그을린 천장",
 "block.lastclass.charred_wall":"불에 탄 콘크리트",
 "block.lastclass.ash_web":"재가 엉긴 잔해",
 "block.lastclass.cloudy_window":"연기에 흐려진 유리",
 "block.lastclass.class_desk":"뒤틀린 학생 책상",
 "block.lastclass.desk_top":"깨진 책상 상판",
 "block.lastclass.archive_shelf":"무너진 기록 선반",
 "block.lastclass.bell_stand":"녹슨 종 받침대",
 "block.lastclass.sealed_gate":"붉게 녹슨 방화문",
 "block.lastclass.last_bell":"청동 학교 종",
 "block.lastclass.final_seat":"검게 그을린 마지막 책상",
 "block.lastclass.past_floor":"멀쩡한 복도 타일",
 "block.lastclass.past_cracked_floor":"낡았지만 온전한 바닥 타일",
 "block.lastclass.past_wall":"빛바랜 교실 회벽",
 "block.lastclass.past_window":"맑은 교실 유리창",
 "block.lastclass.past_desk":"사용감 있는 학생 책상",
 "block.lastclass.past_desk_top":"학생 책상 상판",
 "block.lastclass.past_shelf":"정돈된 도서 선반",
 "block.lastclass.past_bell_stand":"빛나는 종 받침대",
 "entity.lastclass.hallway_chaser":"재의 형체",
 "item.lastclass.class_photo":"젖은 손수건",
 "item.lastclass.teacher_note":"녹아내린 명찰",
 "item.lastclass.fire_report":"찌그러진 트로피",
 "item.lastclass.student_diary":"불탄 일기장",
 "item.lastclass.old_keyring":"잠긴 옥상 열쇠",
 "item.lastclass.voice_cassette":"방송실 카세트",
 "item.lastclass.reply_letter":"화재 조사 기록",
 "item.lastclass.last_photo":"녹아내린 학생증"
})
lang_path.write_text(json.dumps(lang,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")

# Compact transparent inventory icons for story tools and relics.
ITEM_TEX = ROOT / "textures" / "item"
ITEM_TEX.mkdir(parents=True, exist_ok=True)

def icon_canvas():
    return [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]

def put_icon(name, draw):
    canvas = icon_canvas()
    draw(canvas)
    png(ITEM_TEX / f"{name}.png", canvas)
    (ITEMS / f"{name}.json").write_text(json.dumps({
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"lastclass:item/{name}"}
    }, indent=2), encoding="utf-8")
    (ROOT / "items" / f"{name}.json").write_text(json.dumps({
        "model": {"type": "minecraft:model", "model": f"lastclass:item/{name}"}
    }, indent=2), encoding="utf-8")

def flashlight_icon(p):
    for y in range(4, 14):
        for x in range(6, 10):
            p[y][x] = (45, 48, 52, 255)
    for x in range(5, 11):
        p[4][x] = (130, 137, 142, 255)
        p[13][x] = (22, 24, 28, 255)
    for y in range(1, 4):
        for x in range(5, 11):
            p[y][x] = (202, 190, 130, 255)
    p[2][7] = (255, 246, 184, 255)
    for y in range(8, 12):
        p[y][8] = (102, 108, 111, 255)

def glasses_icon(p):
    for x in range(2, 7):
        p[6][x] = p[10][x] = (145, 153, 160, 255)
        p[7][x] = p[9][x] = (145, 153, 160, 255)
    for x in range(9, 14):
        p[6][x] = p[10][x] = (145, 153, 160, 255)
        p[7][x] = p[9][x] = (145, 153, 160, 255)
    for x in (2, 6, 9, 13):
        p[8][x] = (145, 153, 160, 255)
    p[8][7] = p[8][8] = (145, 153, 160, 255)
    for x, y in [(7,5),(8,6),(7,7),(8,8),(9,9),(8,10)]:
        p[y][x] = (165, 45, 37, 255)

def lighter_icon(p):
    for y in range(5, 14):
        for x in range(5, 11):
            p[y][x] = (84, 91, 98, 255)
    for x in range(5, 11):
        p[5][x] = (178, 184, 188, 255)
        p[13][x] = (36, 40, 43, 255)
    for y in range(2, 5):
        for x in range(7, 10):
            p[y][x] = (164, 168, 171, 255)
    p[1][8] = (245, 178, 50, 255)
    p[2][7] = (232, 104, 32, 255)
    p[2][8] = (255, 216, 77, 255)
    p[3][8] = (248, 137, 42, 255)

def simple_relic(name, base, accent):
    def draw(p):
        for y in range(3, 14):
            for x in range(4, 12):
                p[y][x] = (*base, 255)
        for x in range(4, 12):
            p[3][x] = (*accent, 255)
            p[13][x] = (*accent, 255)
    put_icon(name, draw)

put_icon("flashlight", flashlight_icon)
put_icon("cracked_glasses", glasses_icon)
put_icon("lighter", lighter_icon)
simple_relic("teacher_note", (117, 87, 61), (195, 151, 94))
simple_relic("fire_report", (108, 102, 94), (193, 151, 63))
simple_relic("bell_fragment", (105, 77, 42), (191, 145, 68))
simple_relic("old_keyring", (111, 112, 113), (201, 166, 85))
simple_relic("student_diary", (91, 54, 39), (173, 130, 78))
simple_relic("voice_cassette", (46, 48, 50), (172, 65, 48))
simple_relic("reply_letter", (192, 178, 145), (115, 80, 54))
simple_relic("last_photo", (77, 82, 89), (192, 165, 109))

# Student uniform atlas for the ending reveal.
student = [[(22, 22, 25) for _ in range(64)] for _ in range(64)]
for y in range(8, 16):
    for x in range(8, 16):
        student[y][x] = (183, 151, 127) if y >= 11 else (31, 29, 31)
for x in (10, 13):
    student[12][x] = (25, 25, 28)
student[14][11] = student[14][12] = (109, 66, 61)
for y in range(20, 32):
    for x in range(20, 28):
        student[y][x] = (174, 177, 177)
for y in range(20, 32):
    student[y][23] = student[y][24] = (41, 64, 91)
for y in range(32, 44):
    for x in range(4, 8):
        student[y][x] = (39, 44, 54)
for y in range(32, 44):
    for x in range(20, 24):
        student[y][x] = (39, 44, 54)
for y in range(20, 32):
    for x in range(44, 48):
        student[y][x] = (169, 173, 174) if y < 29 else (183, 151, 127)
png(ROOT / "textures" / "entity" / "student_echo.png", student)

print("Generated original pixel textures, custom geometry models, story tools and student echo skin.")
