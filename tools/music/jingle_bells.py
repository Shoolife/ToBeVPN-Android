# «Jingle Bells» (J. Pierpont, 1857 — public domain), our own arrangement:
# celesta-like bells for the tune, a soft oom-pah bass, sleigh bells, a light
# room. The whole song (verse, chorus, verse, chorus), coming in softly and
# fading out on a held chord; the app plays it round again.
import sys, numpy as np
from scipy.io import wavfile
from scipy.signal import butter, lfilter

SR = 44100
BPM = 138
BEAT = 60 / BPM
NOTES = {'C':0,'C#':1,'D':2,'D#':3,'E':4,'F':5,'F#':6,'G':7,'G#':8,'A':9,'A#':10,'B':11}
def hz(n):
    name, octv = n[:-1], int(n[-1])
    return 440 * 2 ** ((NOTES[name] + 12 * (octv + 1) - 69) / 12)

# The tune (note, beats). Verse then chorus, key of G.
verse = [
 ('D4',1),('B4',1),('A4',1),('G4',1), ('D4',3),('D4',.5),('D4',.5),
 ('D4',1),('B4',1),('A4',1),('G4',1), ('E4',4),
 ('E4',1),('C5',1),('B4',1),('A4',1), ('F#4',4),
 ('D5',1),('D5',1),('C5',1),('A4',1), ('B4',4),
 ('D4',1),('B4',1),('A4',1),('G4',1), ('D4',4),
 ('D4',1),('B4',1),('A4',1),('G4',1), ('E4',3),('E4',1),
 ('E4',1),('C5',1),('B4',1),('A4',1), ('D5',1),('D5',1),('D5',1),('D5',1),
 ('E5',1),('D5',1),('C5',1),('A4',1), ('G4',2),('D5',2),
]
chorus_a = [('B4',1),('B4',1),('B4',2), ('B4',1),('B4',1),('B4',2), ('B4',1),('D5',1),('G4',1.5),('A4',.5), ('B4',4)]
chorus = chorus_a + [
 ('C5',1),('C5',1),('C5',1.5),('C5',.5), ('C5',1),('B4',1),('B4',1),('B4',.5),('B4',.5),
 ('B4',1),('A4',1),('A4',1),('B4',1), ('A4',2),('D5',2),
] + chorus_a + [
 ('C5',1),('C5',1),('C5',1.5),('C5',.5), ('C5',1),('B4',1),('B4',1),('B4',.5),('B4',.5),
 ('D5',1),('D5',1),('C5',1),('A4',1), ('G4',4),
]
tune = (verse + chorus) * 2
# One chord a bar (root, fifth).
bars = ['G','G','G','C', 'C','D','D7','G', 'G','G','G','C', 'C','D','D7','G',
        'G','G','G','G', 'C','G','A','D7', 'G','G','G','G', 'C','G','D7','G'] * 2
CH = {'G':('G2','D3'),'C':('C3','G2'),'D':('D3','A2'),'D7':('D3','A2'),'A':('A2','E3')}
total_beats = sum(d for _, d in tune)
assert abs(total_beats - 4 * len(bars)) < 1e-6, (total_beats, len(bars))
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
    add(bell(hz(n), 2.0, 0.07), L/SR - 4*BEAT)
# Bass: root on 1, fifth on 3; a soft chord tick on 2 and 4.
for b, ch in enumerate(bars):
    r, fifth = CH[ch]
    t0 = b * 4 * BEAT
    add(bass(hz(r), BEAT*1.5, 0.30), t0)
    add(bass(hz(fifth), BEAT*1.5, 0.24), t0 + 2*BEAT)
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
    acc = 1.0 if (beat % 2 == 1) else (0.5 if beat % 1 == 0 else 0.3)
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
