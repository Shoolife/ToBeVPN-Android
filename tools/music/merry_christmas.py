# «We Wish You a Merry Christmas» (traditional English carol — public domain),
# our own arrangement for the greetings to our own (FriendSecret.kt): bouncy
# 3/4, celesta-like bells for the tune, an oom-pah-pah bass, sleigh bells, a
# light room. Verse, verse, chorus, verse; comes in softly, fades on a held
# chord; the app plays it round again.
# python3 tools/music/merry_christmas.py out.wav && ffmpeg -i out.wav -c:a libvorbis -q:a 4 app/src/main/res/raw/friend_secret_music.ogg
import sys, numpy as np
from scipy.io import wavfile
from scipy.signal import butter, lfilter

SR = 44100
BPM = 176
BEAT = 60 / BPM
NOTES = {'C':0,'C#':1,'D':2,'D#':3,'E':4,'F':5,'F#':6,'G':7,'G#':8,'A':9,'A#':10,'B':11}
def hz(n):
    name, octv = n[:-1], int(n[-1])
    return 440 * 2 ** ((NOTES[name] + 12 * (octv + 1) - 69) / 12)

# The tune (note, beats), in G, 3/4, after a one-beat pickup.
def verse(last):
    return [
     ('G4',1),('G4',.5),('A4',.5),('G4',.5),('F#4',.5), ('E4',1),('E4',1),('E4',1),
     ('A4',1),('A4',.5),('B4',.5),('A4',.5),('G4',.5), ('F#4',1),('D4',1),('D4',1),
     ('B4',1),('B4',.5),('C5',.5),('B4',.5),('A4',.5), ('G4',1),('E4',1),('D4',.5),('D4',.5),
     ('E4',1),('A4',1),('F#4',1),
    ] + last
chorus = [
 ('G4',1),('G4',1),('G4',1), ('F#4',2),('F#4',1), ('G4',1),('F#4',1),('E4',1), ('D4',2),('A4',1),
 ('B4',1),('A4',.5),('A4',.5),('G4',.5),('G4',.5), ('D5',1),('D4',1),('D4',.5),('D4',.5),
 ('E4',1),('A4',1),('F#4',1), ('G4',2),('D4',1),
]
again = [('G4',2),('D4',1)]
tune = [('D4',1)] + verse(again) + verse(again) + chorus + verse([('G4',3)])
bars = ['G','C','A','D','B','Em','D7','G'] * 2 + ['G','D','Em','D','G','B','D7','G'] + ['G','C','A','D','B','Em','D7','G']
CH = {'G':('G2','D3'),'C':('C3','G2'),'D':('D3','A2'),'D7':('D3','A2'),'A':('A2','E3'),'B':('B2','F#3'),'Em':('E3','B2')}
total_beats = sum(d for _, d in tune)
assert abs(total_beats - (1 + 3 * len(bars))) < 1e-6, (total_beats, len(bars))
L = int(round(total_beats * BEAT * SR))
TAIL = int(3.0 * SR)
out = np.zeros(L + TAIL)
def bell(f, dur, amp):
    n = int((dur + 1.6) * SR); t = np.arange(n) / SR
    env = lambda d: np.exp(-t / d)
    s = (np.sin(2*np.pi*f*t) * env(0.9)
         + 0.35*np.sin(2*np.pi*2*f*t) * env(0.35)
         + 0.12*np.sin(2*np.pi*3*f*t) * env(0.15))
    s *= np.minimum(1, t / 0.003)
    return amp * s

def bass(f, dur, amp):
    n = int((dur + 0.3) * SR); t = np.arange(n) / SR
    s = np.sin(2*np.pi*f*t) + 0.25*np.sin(2*np.pi*2*f*t)
    env = np.minimum(1, t/0.01) * np.exp(-t/0.45)
    return amp * s * env

def add(x, at):
    i = int(at * SR); j = min(len(out), i + len(x)); out[i:j] += x[:j-i]

# Tune, an octave up (bells), with a softer octave below for body.
t = 0.0
for n, d in tune:
    f = hz(n)
    add(bell(f*2, d*BEAT, 0.32), t)
    add(bell(f, d*BEAT, 0.12), t)
    t += d * BEAT
# The ending: a soft G chord held under the last note.
for n in ('G3','B3','D4','G4'):
    add(bell(hz(n), 2.4, 0.07), L/SR - 3*BEAT)
# Bass: root on 1, a soft fifth on 2 and 3 (oom-pah-pah), after the pickup.
for b, ch in enumerate(bars):
    r, fifth = CH[ch]
    t0 = (1 + b * 3) * BEAT
    add(bass(hz(r), BEAT*1.2, 0.30), t0)
    add(bass(hz(fifth), BEAT*0.6, 0.15), t0 + BEAT)
    add(bass(hz(fifth), BEAT*0.6, 0.15), t0 + 2*BEAT)
# Sleigh bells: a few small metal jingles (inharmonic high tones, slightly
# detuned, each struck a hair apart), not noise, on the eighths.
def jingle(amp):
    n = int(0.16*SR); tt = np.arange(n)/SR; s = np.zeros(n)
    for f in (3150, 3720, 4410, 5230):
        for k in range(3):
            d = int(rng.integers(0, int(0.012*SR)))
            ff = f * (1 + rng.uniform(-0.015, 0.015))
            part = np.sin(2*np.pi*ff*tt[:n-d] + rng.uniform(0, 6.28)) * np.exp(-tt[:n-d]/0.045)
            s[d:] += part
    s *= np.minimum(1, tt/0.002)
    return amp * s / 12
rng = np.random.default_rng(7)
beats_total = int(total_beats*2)
for k in range(beats_total):
    beat = k / 2
    # Strong on each bar's first beat (after the pickup), lighter between.
    acc = 1.0 if ((beat - 1) % 3 == 0) else (0.5 if beat % 1 == 0 else 0.3)
    add(jingle(0.10 * acc), beat * BEAT)
# The room: a smooth algorithmic reverb (parallel damped combs, then
# allpasses), lightly mixed; no noise in it.
def comb_fast(x, d, g, damp):
    # Block form of the same comb (d samples apart, so blocks of d are independent).
    y = np.zeros(len(x)); prev = np.zeros(d); lp = np.zeros(d)
    for s0 in range(0, len(x), d):
        blk = x[s0:s0+d]
        m = len(blk)
        lp[:m] = prev[:m] * (1 - damp) + lp[:m] * damp
        cur = blk + lp[:m] * g
        y[s0:s0+m] = prev[:m]
        prev = np.concatenate([cur, prev[m:]])
    return y
def allpass(x, d, g):
    y = np.zeros(len(x)); buf = np.zeros(len(x) + d)
    for s0 in range(0, len(x), d):
        blk = x[s0:s0+d]; m = len(blk)
        b = buf[s0:s0+m]
        y[s0:s0+m] = -blk + b
        buf[s0+d:s0+d+m] = blk + b * g
    return y
wet = sum(comb_fast(out, int(SR*ms/1000), 0.80, 0.35) for ms in (29.7, 37.1, 41.1, 43.7)) / 4
for ms in (5.0, 1.7):
    wet = allpass(wet, int(SR*ms/1000), 0.7)
mix = out + 0.18 * wet
# A gentle top cut (the bells and jingles without fizz).
bl, al = butter(2, 9000/(SR/2), 'low'); mix = lfilter(bl, al, mix)
# Played once: the last G rings out over a soft held chord, then fades.
end = int(L + 2.5*SR)
loop = mix[:end].copy()
fade = int(3.0*SR); loop[-fade:] *= np.linspace(1, 0, fade) ** 2
rise = int(1.5*SR); loop[:rise] *= np.linspace(0, 1, rise) ** 2
loop = np.concatenate([loop, np.zeros(int(0.8*SR))])  # a breath before it starts again
loop /= np.abs(loop).max() / 0.85
stereo = np.stack([loop, np.roll(loop, int(0.012*SR)) * 0.97], 1)  # a little width
wavfile.write(sys.argv[1], SR, (stereo * 32767).astype(np.int16))
print('ok', len(loop) / SR, 's')
