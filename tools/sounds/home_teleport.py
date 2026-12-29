#!/usr/bin/env python3
"""Makes the sounds of the home teleport: a wind that swells until the reader is gone, and what is left of it where they arrive.

Everything is computed from noise and simple waves, with no recording in it. The same script gives the same samples.

    python3 -B tools/sounds/home_teleport.py --ffmpeg /path/to/ffmpeg [--keep folder]

It needs an ffmpeg with libvorbis, and writes common/src/main/resources/assets/wildycraft/sounds/home_teleport/*.ogg. Both sounds
are cut from one piece, in which the traveller vanishes after 1.2 seconds. The traveller hears them in stereo. The game only
places sounds with one channel in the world, so there is one of each of those for everybody else. ``--keep`` also leaves the
whole piece there as .wav. It prints the peak and the loudness of each, and fails if one is bad."""
import argparse
import array
import math
import multiprocessing
import multiprocessing.pool
import pathlib
import random
import subprocess
import sys
import tempfile
import wave

RATE = 44100
SECONDS = 7.6
SIZE = int(RATE * SECONDS)
OUT = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/wildycraft/sounds/home_teleport"
TURN = 2 * math.pi
ROOT = 138.59  # D flat, the note of the beacon's hum before it.
# The filters of the winds follow their tunes once in so many samples.
STEP = 32
# Partials: ratio, loudness, and how fast each dies compared with the first.
GLASS = ((1, 1, 1), (2.01, 0.16, 1.6), (2.76, 0.12, 2.4), (5.4, 0.04, 5))
VOICE = ((1, 1, 1), (2, 0.28, 1.1), (3, 0.12, 1.3), (4, 0.05, 1.6))
LOUDNESS = 0.17


def note(semitones):
    return ROOT * 2 ** (semitones / 12)


def ramp(t, a, b):
    f = max(0.0, min(1.0, (t - a) / (b - a)))
    return f * f * (3 - 2 * f)


class Mix:
    """Two ears, each with a part that is heard as it is and a part that goes through the echo."""

    def __init__(self):
        self.dry = [array.array("d", bytes(8 * SIZE)) for _ in range(2)]
        self.wet = [array.array("d", bytes(8 * SIZE)) for _ in range(2)]

    def add(self, k, y, left, right, wet):
        self.dry[0][k] += y * left * (1 - wet)
        self.dry[1][k] += y * right * (1 - wet)
        self.wet[0][k] += y * left * wet
        self.wet[1][k] += y * right * wet

    def tone(self, at, hertz, seconds, loud, pan, partials, attack=0.01, decay=1.0, wet=0.5, rising=False, vibrato=0.0):
        start, size = int(at * RATE), int(seconds * RATE)
        left, right = math.cos((pan + 1) * math.pi / 4) * loud, math.sin((pan + 1) * math.pi / 4) * loud
        for ratio, amount, quick in partials:
            step, phase = TURN * hertz * ratio / RATE, 0.0
            for i in range(min(size, SIZE - start)):
                t = i / RATE
                if rising:
                    shape = (t / seconds) ** 3 * min(1, (seconds - t) / 0.03)
                elif t < attack:
                    shape = (t / attack) ** 2 * (3 - 2 * t / attack)
                else:
                    shape = math.exp(-(t - attack) * quick / decay) * min(1, (seconds - t) / 0.05)
                phase += step * (1 + vibrato * math.sin(TURN * 4.6 * t))
                self.add(start + i, amount * shape * math.sin(phase), left, right, wet)

    def air(self, seed, loud, hertz, narrow, pan, wet, start, stop):
        """Noise through a filter that moves: loud, hertz and pan are functions of time."""
        dice = random.Random(seed)
        low = band = gain = tune = 0.0
        left = right = 0.7
        for i in range(int(start * RATE), min(SIZE, int(stop * RATE))):
            if i % STEP == 0:
                t = i / RATE
                gain = loud(t)
                tune = 2 * math.sin(math.pi * min(7000, hertz(t)) / RATE)
                side = max(-1, min(1, pan(t)))
                left, right = math.cos((side + 1) * math.pi / 4), math.sin((side + 1) * math.pi / 4)
            low += tune * band
            band += tune * (dice.uniform(-1, 1) - low - narrow * band)
            self.add(i, gain * band * narrow ** 0.5, left, right, wet)

    def ears(self):
        with multiprocessing.Pool(2) as pool:
            return pool.starmap(echo, ((self.dry[ear], self.wet[ear], ear) for ear in range(2)))


def echo(dry, wet, ear):
    """The room around it, without anything below what small speakers play."""
    total = array.array("d", bytes(8 * SIZE))
    for delay in (0.0297, 0.0371, 0.0411, 0.0437, 0.0533, 0.0617):
        size = int(RATE * delay * (1 + 0.012 * ear))
        line, held, back = [0.0] * size, 0.0, 10 ** (-3 * size / RATE / 2.6)
        for i in range(SIZE):
            old = line[i % size]
            held += 0.45 * (old - held)
            line[i % size] = wet[i] + back * held
            total[i] += old / 6
    for size in (int(0.0051 * RATE), int(0.0127 * RATE)):
        line = [0.0] * size
        for i in range(SIZE):
            old = line[i % size]
            x = total[i] + 0.6 * old
            line[i % size] = x
            total[i] = old - 0.6 * x
    slow = 0.0
    for i in range(SIZE):
        y = dry[i] + 2.2 * total[i]
        slow += 0.006 * (y - slow)
        total[i] = y - slow
    return total


def travel():
    """All that happens until the traveller is gone: a drawn breath, glass that rises, and a gust with pages in it."""
    m = Mix()
    m.air(1, lambda t: 0.6 * ramp(t, 0, 0.95) ** 2 * (1 - ramp(t, 0.85, 1.2)), lambda t: 450 + 3000 * ramp(t, 0.1, 1.15), 0.5,
          lambda t: -0.6 + 0.6 * t, 0.3, 0, 1.3)
    for semitone, pan in ((12, -0.4), (19, 0.4), (26, 0.0)):
        m.tone(0.1, note(semitone + 12), 1.08, 0.18, pan, GLASS, rising=True)

    def gust(t):
        return ramp(t, 0.25, 1.15) ** 2 * (1 - ramp(t, 1.28, 2.25))

    def side(t):
        return 0.9 - 1.8 * ramp(t, 0.7, 1.8)

    # It stays above the low notes of the chord that follows.
    m.air(7, lambda t: 0.95 * gust(t), lambda t: 420 + 700 * gust(t), 0.35, side, 0.12, 0, 2.4)
    m.air(8, lambda t: 0.42 * gust(t) ** 1.5, lambda t: 760 + 900 * gust(t) + 40 * math.sin(t * 11), 0.06, side, 0.2, 0, 2.4)
    dice = random.Random(5)
    at, i = 0.35, 0
    while at < 2.1:
        loud = 0.42 * (((at - 0.35) / 0.8) ** 1.5 if at < 1.15 else math.exp(-(at - 1.15) / 0.4))
        size, pitch = dice.uniform(0.03, 0.055), dice.uniform(1500, 3000)
        m.air(100 + i, lambda t: loud * ramp(t, at, at + 0.35 * size) * (1 - ramp(t, at + 0.4 * size, at + size)),
              lambda t: pitch * (0.7 + 0.8 * (t - at) / size), 0.8, lambda t: 0.75 * math.sin(at * 6), 0.2, at, at + size)
        at += dice.uniform(0.8, 1.2) / (8 + 26 * math.exp(-abs(at - 1.15) / 0.4))
        i += 1
    return m.ears()


def homecoming():
    """What the traveller comes to: the breath let go, a warm chord that opens as the gust falls, and two notes that come to rest."""
    m = Mix()
    m.air(2, lambda t: 0.3 * ramp(t, 1.5, 2.0) * math.exp(-max(0, t - 2.0) / 0.6),
          lambda t: 500 + 1500 * math.exp(-max(0, t - 1.5) / 0.7), 0.7, lambda t: -0.5 + 0.6 * (t - 1.2), 0.45, 1.4, 4.5)
    for i, (semitone, loud) in enumerate(((0, 0.36), (7, 0.32), (12, 0.32), (16, 0.26), (19, 0.22), (26, 0.13))):
        for detune, pan in ((0.997, -0.7), (1.0, 0.0), (1.0035, 0.7)):
            m.tone(1.14 + 0.07 * i, note(semitone) * detune, 5.2, loud * 0.4, pan * (0.4 + 0.1 * i), VOICE, 0.24 + 0.06 * i, 1.8,
                   vibrato=0.0015)
    m.tone(2.62, note(26), 3.5, 0.22, -0.25, GLASS, 0.012, 0.9, 0.6)
    m.tone(3.12, note(24), 4.2, 0.26, 0.2, GLASS, 0.012, 1.3, 0.6)
    return m.ears()


def loudest(ears, window=RATE // 5):
    return max(math.sqrt(sum(x * x for ear in ears for x in ear[a:a + window]) / len(ears) / window)
               for a in range(0, len(ears[0]) - window, window))


def cut(ears, start, stop, rise, fall, gain):
    """Part of the piece, as loud as in the whole, that begins and ends in silence."""
    first, last = int(start * RATE), min(SIZE, int(stop * RATE))
    return [[math.tanh(ear[i] * gain) * min(1, (i - first) / (rise * RATE), (last - 1 - i) / (fall * RATE)) for i in range(first, last)]
            for ear in ears]


def write_wav(path, ears):
    data = array.array("h", (round(32000 * max(-1.0, min(1.0, x))) for frame in zip(*ears) for x in frame))
    if sys.byteorder == "big":
        data.byteswap()
    with wave.open(str(path), "wb") as file:
        file.setnchannels(len(ears))
        file.setsampwidth(2)
        file.setframerate(RATE)
        file.writeframes(data.tobytes())


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--ffmpeg", default="ffmpeg")
    parser.add_argument("--keep", type=pathlib.Path)
    options = parser.parse_args()
    with multiprocessing.pool.ThreadPool(2) as pool:
        away, there = pool.map(lambda make: make(), (travel, homecoming))
    whole = [array.array("d", (x + y for x, y in zip(a, b))) for a, b in zip(away, there)]
    gain = LOUDNESS / loudest(whole)
    sounds = {"depart": cut(away, 0, 2.6, 0.01, 0.3, gain), "arrive": cut(whole, 1.1, SECONDS, 0.05, 0.8, gain)}
    bad = 0
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        for name, ears in sounds.items():
            for suffix, channels in (("_own", ears), ("", [[(x + y) / 2 for x, y in zip(*ears)]])):
                path = pathlib.Path(folder) / (name + suffix + ".wav")
                write_wav(path, channels)
                top, loud = max(abs(x) for ear in channels for x in ear), loudest(channels)
                fine = 0.05 < loud < 0.4 and top < 0.999
                bad += not fine
                print("%s: peak %.2f, loudness %.3f%s" % (path.stem, top, loud, "" if fine else ", BAD"))
                subprocess.run([options.ffmpeg, "-v", "error", "-y", "-i", str(path), "-c:a", "libvorbis", "-q:a", "4", "-map_metadata", "-1",
                                "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / (path.stem + ".ogg"))], check=True)
    if options.keep:
        options.keep.mkdir(parents=True, exist_ok=True)
        write_wav(options.keep / "home_teleport.wav", cut(whole, 0, SECONDS, 0.01, 0.8, gain))
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
