#!/usr/bin/env python3
"""Makes the sounds of Gielinor's arctic lands: a wind that never ends, and ice that groans far away.

Everything is computed from noise and simple waves, with no recording in it. The same script gives the same samples.

    python3 -B tools/sounds/arctic.py --ffmpeg /path/to/ffmpeg [--keep folder]

It needs an ffmpeg with libvorbis, and writes common/src/main/resources/assets/wildycraft/sounds/ambient/arctic/*.ogg.
``--keep`` also leaves the loop there as .wav and .mp3 to listen to, twice in a row so that its seam can be heard. It prints the
peak, the loudness and the step at the seam of each, and fails if one is bad."""
import argparse
import array
import math
import multiprocessing
import pathlib
import random
import subprocess
import sys
import tempfile
import wave

RATE = 44100
OUT = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/wildycraft/sounds/ambient/arctic"
LOOP_SECONDS = 48
# The filters follow the gusts once in so many samples.
STEP = 32
# Strong gusts: when each is at its height, how long it rises and falls, in seconds, and how strong it is.
GUSTS = ((6.5, 2.6, 5.0, 0.75), (17.0, 1.6, 3.6, 0.5), (25.5, 3.4, 6.5, 1.0), (38.0, 1.3, 2.8, 0.45), (42.5, 2.2, 4.2, 0.7))
TURN = 2 * math.pi


def gust(time, lag=0.0):
    """How hard it blows, from 0 to about 1. It has the same value and slope at both ends of the loop."""
    part = TURN * (time - lag) / LOOP_SECONDS
    value = 0.27 + 0.07 * math.sin(2 * part + 0.8) + 0.06 * math.sin(5 * part + 2.1) + 0.04 * math.sin(11 * part + 4.0) \
        + 0.03 * math.sin(23 * part + 1.0)
    for middle, rise, fall, strength in GUSTS:
        away = (time - lag - middle + LOOP_SECONDS / 2) % LOOP_SECONDS - LOOP_SECONDS / 2
        value += 0.62 * strength * math.exp(-(away / (rise if away < 0 else fall)) ** 2 * 1.6)
    return max(0.0, min(1.0, value))


def side(seed):
    """One ear's half of the wind. It runs around the loop twice and keeps the second lap, in which the filters start where they
    end, so the seam is a step like any other."""
    noise = random.Random(seed)
    size = LOOP_SECONDS * RATE
    white = [noise.uniform(-1, 1) for _ in range(size)]
    lag = 0.0 if seed == 1 else 0.35
    waver = 0.0 if seed == 1 else 1.7
    out = array.array("d", bytes(8 * size))
    # The deep rush, in two steps, the hiss of snow, and three voices that howl.
    low = lower = deep = hiss = hissing = 0.0
    voices = [[0.0, 0.0] for _ in range(3)]
    for lap in range(2):
        for start in range(0, size, STEP):
            time = start / RATE
            blow = gust(time, lag)
            part = TURN * time / LOOP_SECONDS
            wobble = math.sin(7 * part + waver) + 0.6 * math.sin(17 * part + 2 * waver) + 0.3 * math.sin(41 * part)
            rush = 1 - math.exp(-TURN * (130 + 620 * blow * blow) / RATE)
            tunes = (
                # Frequency, how narrow, how loud.
                (300 + 230 * blow + 16 * wobble, 0.07, 1.7 * blow ** 1.2),
                (470 + 420 * blow - 22 * wobble, 0.045, 1.5 * blow ** 1.7),
                (980 + 620 * blow + 34 * wobble, 0.03, 0.6 * max(0.0, blow - 0.35) ** 1.5))
            tuned = [(2 * math.sin(math.pi * hertz / RATE), narrow, narrow ** 0.5 * loud) for hertz, narrow, loud in tunes]
            deep_gain = 1.6 + 1.5 * blow
            hiss_gain = 0.012 + 0.075 * blow * blow
            for i in range(start, min(start + STEP, size)):
                x = white[i]
                low += rush * (x - low)
                lower += rush * (low - lower)
                # Without the rumble below what small speakers can play.
                deep += 0.006 * (lower - deep)
                hiss += 0.5 * (x - hiss)
                hissing += 0.18 * (hiss - hissing)
                y = deep_gain * (lower - deep) + hiss_gain * (hiss - hissing)
                for voice, (tune, narrow, loud) in zip(voices, tuned):
                    voice[0] += tune * voice[1]
                    voice[1] += tune * (x - voice[0] - narrow * voice[1])
                    y += loud * voice[1]
                if lap:
                    out[i] = y
    return out


def wind():
    with multiprocessing.Pool(2) as pool:
        left, right = pool.map(side, (1, 2))
    # A little of each in the other, or it would sound like two winds in headphones.
    return [[0.8 * a + 0.2 * b for a, b in zip(left, right)], [0.2 * a + 0.8 * b for a, b in zip(left, right)]]


def echoes(dry, seconds, damp):
    """The valley around it: a few long echoes that lose their edge."""
    out = [[], []]
    for ear, delays in enumerate(((0.0713, 0.1013, 0.1327, 0.1711), (0.0757, 0.0971, 0.1381, 0.1663))):
        total = [0.0] * len(dry)
        for delay in delays:
            size = int(delay * RATE)
            line, lost = [0.0] * size, 0.0
            back = 10 ** (-3 * delay / seconds)
            for i, x in enumerate(dry):
                held = line[i % size]
                lost += damp * (held - lost)
                line[i % size] = x + back * lost
                total[i] += held
        out[ear] = [0.42 * x + 0.22 * wet for x, wet in zip(dry, total)]
    return out


def groan(seed, seconds, pitch, bends, cracks):
    """Ice under strain: it sticks and slips so fast that it hums, and the hum bends. Sharp cracks run through the sheet, whose
    high tones arrive before the low ones."""
    dice = random.Random(seed)
    size = int(seconds * RATE)
    dry = [0.0] * size
    phase = rough = body = mouth = 0.0
    for i in range(size):
        time = i / RATE
        part = time / (0.62 * seconds)
        if part < 1:
            hertz = pitch * (1 + sum(depth * math.sin(TURN * (turns * part + shift)) for depth, turns, shift in bends))
            rough += 0.002 * (dice.uniform(-1, 1) - rough)
            phase = (phase + hertz * (1 + 9 * rough) / RATE) % 1
            slip = math.exp(-9 * phase) - 0.11 + 0.25 * dice.uniform(-1, 1) * math.exp(-14 * phase)
            swell = math.sin(math.pi * part) ** 1.5 * (0.7 + 0.3 * math.sin(TURN * (2.3 * part + 0.2)))
            body += 0.075 * (slip * swell - body)
            mouth += 0.06 * (body - mouth)
            dry[i] = 1.5 * mouth
    for when, loud, top in cracks:
        start, turn = int(when * RATE), 0.0
        for i in range(start, min(size, start + int(0.55 * RATE))):
            time = (i - start) / RATE
            turn += (90 + top / (1 + 55 * time)) / RATE
            dry[i] += loud * min(1, time * 900) * math.exp(-8.5 * time) * math.sin(TURN * turn)
    ears = echoes(dry, 2.4, 0.24)
    # Nothing is cut off at either end.
    for ear in ears:
        for i in range(size):
            ear[i] *= min(1, i / 400, (size - 1 - i) / (0.7 * RATE))
    return ears


# Name: seed, seconds, pitch, how it bends (depth, turns, shift), cracks (when, how loud, how high).
GROANS = {
    "groan1": (11, 6.5, 74, ((0.22, 0.5, 0.0), (0.05, 3.1, 0.3)), ((3.6, 0.16, 900), (3.85, 0.07, 1200))),
    "groan2": (12, 7.5, 58, ((-0.16, 0.75, 0.1), (0.07, 2.2, 0.0)), ((0.35, 0.2, 1300),)),
    "groan3": (13, 5.5, 92, ((0.3, 0.35, 0.5), (0.04, 4.3, 0.1)), ((0.2, 0.09, 700), (1.9, 0.18, 1500), (2.05, 0.08, 1100))),
    "groan4": (14, 6.0, 66, ((0.12, 1.4, 0.2), (0.08, 0.6, 0.6)), ()),
}


def scaled(ears, peak):
    most = max(max(abs(x) for x in ear) for ear in ears)
    return [[x * peak / most for x in ear] for ear in ears]


def write(path, ears, times=1):
    frames = array.array("h", (round(32767 * x) for pair in zip(*ears) for x in pair))
    with wave.open(str(path), "wb") as out:
        out.setnchannels(2)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(frames.tobytes() * times)


def read(ffmpeg, path):
    raw = subprocess.run([ffmpeg, "-v", "error", "-i", str(path), "-f", "s16le", "-ac", "2", "-ar", str(RATE), "-"],
                         check=True, capture_output=True).stdout
    samples = array.array("h", raw)
    return [[x / 32768 for x in samples[ear::2]] for ear in (0, 1)]


def decibels(value):
    return 20 * math.log10(max(value, 1e-9))


def checked(name, ears, loops):
    """What a player gets to hear, after the encoder."""
    peak = max(max(map(abs, ear)) for ear in ears)
    loud = math.sqrt(sum(x * x for ear in ears for x in ear) / sum(map(len, ears)))
    problems = ["it clips"] if peak > 0.98 else []
    line = "%-7s %5.1f s, peak %6.1f dB, average %6.1f dB" % (name, len(ears[0]) / RATE, decibels(peak), decibels(loud))
    if loops:
        steps = [sorted(abs(b - a) for a, b in zip(ear, ear[1:])) for ear in ears]
        usual = max(step[int(0.999 * len(step))] for step in steps)
        seam = max(abs(ear[0] - ear[-1]) for ear in ears)
        # The loudness in the 50 ms on both sides of it.
        near = RATE // 20
        before, after = (math.sqrt(sum(x * x for ear in ears for x in part(ear)) / (2 * near))
                         for part in (lambda ear: ear[-near:], lambda ear: ear[:near]))
        change = abs(decibels(before) - decibels(after))
        line += ", step at the seam %.4f (0.1%% of all steps are over %.4f), change there %.1f dB" % (seam, usual, change)
        problems += ["a click at the seam"] if seam > usual else []
        problems += ["a jump at the seam"] if change > 3 else []
        problems += ["not %d s" % LOOP_SECONDS] if len(ears[0]) != LOOP_SECONDS * RATE else []
    else:
        ends = max(abs(x) for ear in ears for x in (ear[0], ear[-1]))
        problems += ["a click at an end"] if ends > 0.003 else []
    print(line + "".join(" - " + problem.upper() for problem in problems))
    return not problems


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--ffmpeg", default="ffmpeg")
    options.add_argument("--keep", type=pathlib.Path)
    chosen = options.parse_args()
    with multiprocessing.Pool(len(GROANS)) as pool:
        groans = pool.starmap_async(groan, GROANS.values())
        sounds = {"wind": scaled(wind(), 0.62)}
        sounds.update({name: scaled(ears, 0.5) for name, ears in zip(GROANS, groans.get())})
    OUT.mkdir(parents=True, exist_ok=True)
    fine = True
    with tempfile.TemporaryDirectory() as folder:
        for name, ears in sounds.items():
            plain, packed = pathlib.Path(folder) / (name + ".wav"), OUT / (name + ".ogg")
            write(plain, ears)
            subprocess.run([chosen.ffmpeg, "-v", "error", "-y", "-i", str(plain), "-map_metadata", "-1", "-fflags", "+bitexact",
                            "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "3", str(packed)], check=True)
            fine &= checked(name, read(chosen.ffmpeg, packed), name == "wind")
        if chosen.keep:
            chosen.keep.mkdir(parents=True, exist_ok=True)
            for name, ears in sounds.items():
                plain = chosen.keep / ("arctic-" + name + ".wav")
                write(plain, ears, 2 if name == "wind" else 1)
                subprocess.run([chosen.ffmpeg, "-v", "error", "-y", "-i", str(plain), "-c:a", "libmp3lame", "-q:a", "2",
                                str(plain.with_suffix(".mp3"))], check=True)
    return 0 if fine else 1


if __name__ == "__main__":
    sys.exit(main())
