#!/usr/bin/env python3
"""Makes the three sounds of travel and arrival for the home teleport prototype. All of it is computed, with no recording in it.

    python3 -B tools/portal-prototypes/home_endings.py

Writes build/portal-endings/*.wav. The arrival is 1.2 seconds in. Tuned to D flat, the note of the hum that comes before."""
import array, math, multiprocessing, random, wave
from pathlib import Path

RATE, SECONDS, ARRIVE = 44100, 7.6, 1.2
N = int(RATE * SECONDS)
OUT = Path(__file__).resolve().parents[2] / "build/portal-endings"
TAU = 2 * math.pi
ROOT = 138.59  # D flat


def note(semitones):
    return ROOT * 2 ** (semitones / 12)


def ramp(t, a, b):
    f = max(0.0, min(1.0, (t - a) / (b - a)))
    return f * f * (3 - 2 * f)


class Mix:
    def __init__(self):
        self.dry = [array.array("d", bytes(8 * N)) for _ in range(2)]
        self.wet = [array.array("d", bytes(8 * N)) for _ in range(2)]

    def tone(self, at, hertz, seconds, loud, pan=0.0, attack=0.01, decay=None, wet=0.5, partials=((1, 1, 1),), rising=False, vibrato=0.0):
        """Partials are ratio, loudness and how fast it dies compared with the first."""
        start, size = int(at * RATE), int(seconds * RATE)
        decay = decay or seconds / 4
        left, right = math.cos((pan + 1) * math.pi / 4) * loud, math.sin((pan + 1) * math.pi / 4) * loud
        for ratio, amount, quick in partials:
            step = TAU * hertz * ratio / RATE
            if hertz * ratio > 15000:
                continue
            phase = 0.0
            for i in range(max(0, -start), min(size, N - start)):
                t = i / RATE
                if rising:
                    env = (t / seconds) ** 3 * min(1, (seconds - t) / 0.03)
                else:
                    env = (min(1.0, t / attack) if t < attack else math.exp(-(t - attack) * quick / decay)) * min(1, (seconds - t) / 0.05)
                    if t < attack:
                        env = env * env * (3 - 2 * env)
                phase += step * (1 + vibrato * math.sin(TAU * 4.6 * t))
                y = amount * env * math.sin(phase)
                k = start + i
                self.dry[0][k] += y * left * (1 - wet)
                self.dry[1][k] += y * right * (1 - wet)
                self.wet[0][k] += y * left * wet
                self.wet[1][k] += y * right * wet

    def air(self, seed, loud, hertz, narrow, pan=lambda t: 0.0, wet=0.3, start=0.0, stop=SECONDS):
        """Noise through a filter that moves: loud, hertz and pan are functions of time."""
        dice = random.Random(seed)
        low = band = 0.0
        gain = f = 0.0
        left = right = 0.7
        for i in range(int(start * RATE), min(N, int(stop * RATE))):
            if i % 32 == 0:
                t = i / RATE
                gain = loud(t)
                f = 2 * math.sin(math.pi * min(7000, hertz(t)) / RATE)
                p = max(-1, min(1, pan(t)))
                left, right = math.cos((p + 1) * math.pi / 4), math.sin((p + 1) * math.pi / 4)
            low += f * band
            band += f * (dice.uniform(-1, 1) - low - narrow * band)
            y = gain * band * narrow ** 0.5
            self.dry[0][i] += y * left * (1 - wet)
            self.dry[1][i] += y * right * (1 - wet)
            self.wet[0][i] += y * left * wet
            self.wet[1][i] += y * right * wet

    def finish(self, name, seconds, level, gate=None, gain=None):
        out = []
        for ear in range(2):
            size = [int(RATE * d * (1 + 0.012 * ear)) for d in (0.0297, 0.0371, 0.0411, 0.0437, 0.0533, 0.0617)]
            total = array.array("d", bytes(8 * N))
            source = self.wet[ear]
            for n in size:
                line, held, back = [0.0] * n, 0.0, 10 ** (-3 * n / RATE / seconds)
                for i in range(N):
                    old = line[i % n]
                    held += 0.45 * (old - held)
                    line[i % n] = source[i] + back * held
                    total[i] += old / 6
            for n in (int(0.0051 * RATE), int(0.0127 * RATE)):
                line = [0.0] * n
                for i in range(N):
                    old = line[i % n]
                    x = total[i] + 0.6 * old
                    line[i % n] = x
                    total[i] = old - 0.6 * x
            out.append([d + 2.2 * r * (gate(i / RATE) if gate else 1) for i, (d, r) in enumerate(zip(self.dry[ear], total))])
        # Without anything below what small speakers play, evened out by loudness rather than by its highest point.
        for y in out:
            slow = 0.0
            for i in range(N):
                slow += 0.006 * (y[i] - slow)
                y[i] -= slow
        window = RATE // 5
        loudest = max(math.sqrt(sum(x * x for y in out for x in y[a:a + window]) / 2 / window) for a in range(0, N - window, window))
        gain = gain or level / loudest
        data = array.array("h", bytes(4 * N))
        top = 0.0
        for ear in range(2):
            for i in range(N):
                x = math.tanh(out[ear][i] * gain * min(1, (N - i) / (0.8 * RATE)) * min(1, i / 400))
                top = max(top, abs(x))
                data[2 * i + ear] = int(32000 * x)
        OUT.mkdir(parents=True, exist_ok=True)
        with wave.open(str(OUT / (name + ".wav")), "wb") as f:
            f.setnchannels(2)
            f.setsampwidth(2)
            f.setframerate(RATE)
            f.writeframes(data.tobytes())
        print(name, "peak %.2f" % top, " ".join("%.2f" % math.sqrt(sum((v / 32000) ** 2 for v in data[2 * a:2 * a + RATE]) / RATE) for a in range(0, N - RATE // 2, RATE // 2)), flush=True)
        return gain


GLASS = ((1, 1, 1), (2.01, 0.16, 1.6), (2.76, 0.12, 2.4), (5.4, 0.04, 5))
VOICE = ((1, 1, 1), (2, 0.28, 1.1), (3, 0.12, 1.3), (4, 0.05, 1.6))


def homecoming():
    """A breath drawn in, a warm chord that opens like a door, and two notes that come to rest."""
    m = Mix()
    m.air(1, lambda t: 0.9 * ramp(t, 0, 1.12) ** 2.2 * (1 - ramp(t, 1.1, 1.22)), lambda t: 450 + 3000 * ramp(t, 0.1, 1.15), 0.5, lambda t: -0.6 + 0.6 * t, 0.3, 0, 1.3)
    for semitone, pan in ((12, -0.4), (19, 0.4), (26, 0.0)):
        m.tone(0.1, note(semitone + 12), 1.08, 0.16, pan, wet=0.5, partials=GLASS, rising=True)
    # The breath let go, passing from one side to the other.
    m.air(2, lambda t: 0.75 * ramp(t, 1.1, 1.24) * math.exp(-max(0, t - 1.24) / 0.6), lambda t: 500 + 1900 * math.exp(-max(0, t - 1.2) / 0.7), 0.7,
          lambda t: -0.8 + 0.9 * (t - 1.2), 0.45, 1.05, 4.5)
    for i, (semitone, loud) in enumerate(((0, 0.34), (7, 0.3), (12, 0.3), (16, 0.24), (19, 0.2), (26, 0.12))):
        for detune, pan in ((0.997, -0.7), (1.0, 0.0), (1.0035, 0.7)):
            m.tone(1.1 + 0.07 * i, note(semitone) * detune, 5.2, loud * 0.4, pan * (0.4 + 0.1 * i), 0.22 + 0.06 * i, 1.7, 0.5, VOICE, vibrato=0.0015)
    m.tone(2.55, note(26), 3.5, 0.2, -0.25, 0.012, 0.9, 0.6, GLASS)
    m.tone(3.05, note(24), 4.2, 0.24, 0.2, 0.012, 1.3, 0.6, GLASS)
    m.finish("1-homecoming", 2.6, 0.15)


def homecoming_wind(parts="chord wind"):
    """Homecoming, with the gust of Page on the Wind at the moment of the teleport. The wind takes over from the drawn breath and is past before
    the two glass notes. The chord opens as the gust falls. With only some of the parts it makes them for measuring, as loud as in the whole."""
    m = Mix()
    if "chord" in parts:
        m.air(1, lambda t: 0.6 * ramp(t, 0, 0.95) ** 2 * (1 - ramp(t, 0.85, 1.2)), lambda t: 450 + 3000 * ramp(t, 0.1, 1.15), 0.5, lambda t: -0.6 + 0.6 * t, 0.3, 0, 1.3)
        for semitone, pan in ((12, -0.4), (19, 0.4), (26, 0.0)):
            m.tone(0.1, note(semitone + 12), 1.08, 0.18, pan, wet=0.5, partials=GLASS, rising=True)
        m.air(2, lambda t: 0.3 * ramp(t, 1.5, 2.0) * math.exp(-max(0, t - 2.0) / 0.6), lambda t: 500 + 1500 * math.exp(-max(0, t - 1.5) / 0.7), 0.7,
              lambda t: -0.5 + 0.6 * (t - 1.2), 0.45, 1.4, 4.5)
        for i, (semitone, loud) in enumerate(((0, 0.36), (7, 0.32), (12, 0.32), (16, 0.26), (19, 0.22), (26, 0.13))):
            for detune, pan in ((0.997, -0.7), (1.0, 0.0), (1.0035, 0.7)):
                m.tone(1.14 + 0.07 * i, note(semitone) * detune, 5.2, loud * 0.4, pan * (0.4 + 0.1 * i), 0.24 + 0.06 * i, 1.8, 0.5, VOICE, vibrato=0.0015)
        m.tone(2.62, note(26), 3.5, 0.22, -0.25, 0.012, 0.9, 0.6, GLASS)
        m.tone(3.12, note(24), 4.2, 0.26, 0.2, 0.012, 1.3, 0.6, GLASS)
    if "wind" in parts:
        # Swells into the teleport, bursts there and is gone a second later. It stays above the low notes of the chord.
        gust = lambda t: ramp(t, 0.25, 1.15) ** 2 * (1 - ramp(t, 1.28, 2.25))
        side = lambda t: 0.9 - 1.8 * ramp(t, 0.7, 1.8)
        m.air(7, lambda t: 0.95 * gust(t), lambda t: 420 + 700 * gust(t), 0.35, side, 0.12, 0, 2.4)
        m.air(8, lambda t: 0.42 * gust(t) ** 1.5, lambda t: 760 + 900 * gust(t) + 40 * math.sin(t * 11), 0.06, side, 0.2, 0, 2.4)
        # Pages caught in it.
        dice = random.Random(5)
        t, i = 0.35, 0
        while t < 2.1:
            loud = 0.42 * (((t - 0.35) / 0.8) ** 1.5 if t < 1.15 else math.exp(-(t - 1.15) / 0.4))
            size, pitch = dice.uniform(0.03, 0.055), dice.uniform(1500, 3000)
            m.air(100 + i, lambda t, a=t, s=size, l=loud: l * ramp(t, a, a + 0.35 * s) * (1 - ramp(t, a + 0.4 * s, a + s)),
                  lambda t, a=t, s=size, p=pitch: p * (0.7 + 0.8 * (t - a) / s), 0.8, lambda t, a=t: 0.75 * math.sin(a * 6), 0.2, t, t + size)
            t += dice.uniform(0.8, 1.2) / (8 + 26 * math.exp(-abs(t - 1.15) / 0.4))
            i += 1
    return m


def mixed():
    gain = homecoming_wind().finish("4-homecoming-wind", 2.6, 0.17)
    for part in ("chord", "wind"):
        homecoming_wind(part).finish("part-" + part, 2.6, 0, gain=gain)


def page_on_the_wind():
    """Pages caught by a gust that carries everything past, and one long tone of a bowl in the quiet after it."""
    m = Mix()
    dice = random.Random(5)
    flaps = []
    t = 0.0
    while t < 1.15:
        flaps.append((t, 0.15 + 0.85 * (t / 1.15) ** 1.5))
        t += 1 / (9 + 34 * t / 1.15) * dice.uniform(0.8, 1.2)
    while t < 3.0:
        flaps.append((t, 0.8 * math.exp(-(t - 1.15) / 0.65)))
        t += 1 / (4 + 34 * math.exp(-(t - 1.15) / 0.45)) * dice.uniform(0.8, 1.2)
    for i, (at, loud) in enumerate(flaps):
        size, pitch = dice.uniform(0.03, 0.055), dice.uniform(1300, 2900)
        m.air(100 + i, lambda t, a=at, s=size, l=loud: 0.85 * l * ramp(t, a, a + 0.35 * s) * (1 - ramp(t, a + 0.4 * s, a + s)),
              lambda t, a=at, s=size, p=pitch: p * (0.7 + 0.8 * (t - a) / s), 0.8, lambda t, a=at: 0.75 * math.sin(a * 6), 0.25, at, at + size)
    gust = lambda t: ramp(t, 0.15, 1.1) ** 2 * (1 - ramp(t, 1.2, 2.7))
    side = lambda t: 0.9 - 1.8 * ramp(t, 0.6, 1.9)
    m.air(7, lambda t: 1.0 * gust(t), lambda t: 260 + 700 * gust(t), 0.35, side, 0.25, 0, 2.8)
    m.air(8, lambda t: 0.5 * gust(t) ** 1.5, lambda t: 620 + 900 * gust(t) + 40 * math.sin(t * 11), 0.05, side, 0.4, 0, 2.8)
    # The place itself: a light breeze through grass.
    m.air(9, lambda t: 0.1 * ramp(t, 1.8, 3.2) * (1 + 0.5 * math.sin(t * 1.9)) * (1 - ramp(t, 6, 7.5)), lambda t: 1500 + 500 * math.sin(t * 1.3), 0.8, lambda t: 0.4 * math.sin(t), 0.2, 1.8)
    bowl = ((1, 1, 1), (1.0045, 0.8, 1), (2.71, 0.3, 1.5), (2.72, 0.24, 1.6), (5.15, 0.07, 3))
    m.tone(1.28, note(12), 6.2, 0.3, 0.0, 0.05, 2.1, 0.5, bowl)
    m.tone(1.28, note(0), 6.2, 0.12, 0.0, 0.25, 2.0, 0.4)
    m.finish("2-page-on-the-wind", 1.9, 0.145)


def falling_stars():
    """A spiral of glass that climbs out of hearing, a held breath of silence, and stars that come down slower and slower."""
    m = Mix()
    dice = random.Random(11)
    scale = (0, 2, 4, 7, 9)
    step = lambda k: 12 * (k // 5) + scale[k % 5]
    at = 0.0
    for i in range(30):
        m.tone(at, note(12 + step(i * 16 // 29)), 0.6, 0.08 + 0.11 * i / 29, 0.85 * math.sin(i * 0.9), 0.008, 0.11, 0.5, GLASS)
        at += 0.052 - 0.034 * i / 29
    m.air(3, lambda t: 0.5 * ramp(t, 0, 0.92) ** 2.5 * (1 - ramp(t, 0.92, 0.97)), lambda t: 900 + 5000 * ramp(t, 0, 0.95) ** 2, 0.25, lambda t: math.sin(t * 12), 0.2, 0, 1)
    at, k = ARRIVE + 0.02, 17
    for i in range(17):
        slow = i / 16
        jump = (0, 0, 1, -1, 0)[i % 5]
        m.tone(at, note(12 + step(max(0, k + jump))), 2.4, 0.2 * (1 - 0.35 * slow), dice.uniform(-0.8, 0.8) * (1 - 0.6 * slow), 0.006 + 0.012 * slow, 0.35 + 0.5 * slow, 0.6, GLASS)
        at += 0.075 + 0.2 * slow ** 1.6 + dice.uniform(-0.015, 0.015)
        k -= 1
    m.tone(at + 0.12, note(12), 3.4, 0.26, 0.0, 0.02, 1.3, 0.6, GLASS)
    for semitone, loud in ((0, 0.2), (7, 0.16), (16, 0.1), (21, 0.06)):
        for detune, pan in ((0.998, -0.6), (1.0025, 0.6)):
            m.tone(1.35, note(semitone) * detune, 5.8, loud * 0.5, pan, 1.1, 2.2, 0.4, VOICE, vibrato=0.002)
    m.air(4, lambda t: 0.16 * ramp(t, 1.15, 1.5) * math.exp(-max(0, t - 1.5) / 1.1), lambda t: 4200 - 700 * (t - 1.2), 0.5, lambda t: 0.5 * math.sin(3 * t), 0.5, 1.1, 5)
    m.finish("3-falling-stars", 3.0, 0.135, lambda t: 1 - 0.93 * ramp(t, 0.93, 1.0) * (1 - ramp(t, 1.18, 1.22)))


if __name__ == "__main__":
    runs = [multiprocessing.Process(target=f) for f in (homecoming, page_on_the_wind, falling_stars, mixed)]
    for r in runs:
        r.start()
    for r in runs:
        r.join()
    raise SystemExit(any(r.exitcode for r in runs))
