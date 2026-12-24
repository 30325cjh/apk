#!/usr/bin/env python3
import math, random, wave
from pathlib import Path
OUT=Path("mod/src/main/resources/assets/lastclass/sounds")
OUT.mkdir(parents=True,exist_ok=True)
RATE=22050

def write(name,duration,fn):
    rng=random.Random(name)
    frames=bytearray()
    for i in range(int(RATE*duration)):
        t=i/RATE
        v=max(-1.0,min(1.0,fn(t,duration,rng)))
        s=int(v*32767)
        frames.extend((s & 255,(s>>8)&255))
    with wave.open(str(OUT/(name+".wav")),"wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes(frames)

def wind(t,d,r):
    n=r.uniform(-1,1)
    slow=0.55+0.45*math.sin(2*math.pi*0.13*t)
    return (0.08*n+0.025*math.sin(2*math.pi*37*t))*slow

def heartbeat(t,d,r):
    phase=t%1.15
    def thump(center,amp):
        x=(phase-center)
        return amp*math.exp(-((x/0.055)**2))*math.sin(2*math.pi*(43-18*max(0,x))*x)
    return thump(.04,.85)+thump(.24,.55)

def crackle(t,d,r):
    v=r.uniform(-0.02,0.02)
    if r.random()<0.018:
        v+=r.uniform(-.8,.8)*math.exp(-((t-round(t*18)/18)/.025)**2)
    return v+0.015*math.sin(2*math.pi*53*t)

def bell(t,d,r):
    env=math.exp(-3.2*t)
    return env*(.55*math.sin(2*math.pi*437*t)+.25*math.sin(2*math.pi*653*t)+.14*math.sin(2*math.pi*891*t))
write("ash_wind",9.0,wind)
write("panic_heartbeat",4.6,heartbeat)
write("fire_crackle",7.0,crackle)
write("wrong_bell",5.5,bell)
print("Generated original ambience, heartbeat, fire and bell WAVs.")
