#!/usr/bin/env python3
"""Turns recorded frames and the list of played sounds into an MP4 (30 fps, with sound) and a GIF (15 fps)."""
import json, os, subprocess, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
FFMPEG = os.environ.get("FFMPEG", "ffmpeg")
NAMES = {"1": "mist-crossing", "2": "homeward-path", "3": "runic-chalk", "4": "home-teleport"}
# Sound of the travel and arrival of the home teleport; home_endings.py makes it, and others. How long before the arrival it begins is LEAD.
ENDING = "4-homecoming-wind"
LEAD = 1.2
ASSETS = Path.home() / ".gradle/caches/fabric-loom/assets"
FPS, WIDTH = 30, 800


def sound_file(path, index):
    space, rest = path.split(":", 1)
    if space == "minecraft":
        entry = index.get("minecraft/" + rest)
        return entry and ASSETS / "objects" / entry["hash"][:2] / entry["hash"]
    own = ROOT / "common/src/main/resources/assets" / space / rest
    return own if own.is_file() else None


def make(clip, folder, out):
    if clip[0] == "4":  # 4A0 to 4AC, the ways in which the inner circle comes about
        film(clip, folder, out, out / ("4A-" + clip[2]), ENDING, False)
    else:
        film(clip, folder, out, out / ("%s-%s" % (clip, NAMES[clip[0]])), None, True)


def film(clip, folder, out, base, ending, gif):
    frames = folder / "frames"
    count = len(list(frames.glob("*.png")))
    seconds = count / FPS
    index = json.loads(next((ASSETS / "indexes").glob("26.1.2-*.json")).read_text())["objects"]
    inputs, graph, labels = [], [], []
    for line in (folder / "sounds.txt").read_text().splitlines():
        frame, path, volume, pitch, range_, distance = line.split(" ")
        if path == "mark:arrive" and ending:
            n = len(inputs) // 2 + 1
            inputs += ["-i", str(ROOT / "build/portal-endings" / (ending + ".wav"))]
            graph.append("[%d:a]aformat=sample_rates=44100:channel_layouts=stereo,adelay=%d:all=1[s%d]" % (n, max(0, int((int(frame) / FPS - LEAD) * 1000)), n))
            labels.append("[s%d]" % n)
            continue
        if path.startswith("mark:"):
            continue
        file = sound_file(path, index)
        gain = min(1.0, float(volume)) * max(0.0, 1 - float(distance) / max(float(range_), 1))
        if file is None or gain < 0.02:
            continue
        n = len(inputs) // 2 + 1
        inputs += ["-i", str(file)]
        graph.append("[%d:a]aformat=sample_rates=44100:channel_layouts=stereo,asetrate=%d,aresample=44100,volume=%.3f,adelay=%d:all=1[s%d]"
                     % (n, 44100 * float(pitch), min(1, gain * 1.7) if ending else gain * .8, int(frame) * 1000 // FPS, n))
        labels.append("[s%d]" % n)
    source = ["-framerate", str(FPS), "-i", str(frames / "%05d.png")]
    run = lambda *a: subprocess.run([FFMPEG, "-v", "error", "-y", *map(str, a)], check=True)
    video = "[0:v]scale=%d:-2:flags=lanczos,format=yuv420p[v]" % WIDTH
    if labels:
        # The sound first and on its own, padded to a fixed length: mixed along with the pictures and padded without end, ffmpeg sometimes never ended.
        graph.append("%samix=inputs=%d:normalize=0:duration=longest,alimiter=limit=0.9,apad=whole_dur=%.3f,atrim=0:%.3f,afade=t=out:st=%.3f:d=0.6[a]"
                     % ("".join(labels), len(labels), seconds, seconds, max(0, seconds - .6)))
        sound = folder / "sound.wav"
        run("-f", "lavfi", "-t", "0.1", "-i", "anullsrc", *inputs, "-filter_complex", ";".join(graph), "-map", "[a]", sound)
        run(*source, "-i", sound, "-filter_complex", video, "-map", "[v]", "-map", "1:a", "-c:a", "aac", "-b:a", "128k",
            "-c:v", "libx264", "-crf", "20", "-preset", "slow", "-movflags", "+faststart", "%s.mp4" % base)
    else:
        run(*source, "-filter_complex", video, "-map", "[v]", "-c:v", "libx264", "-crf", "20", "-movflags", "+faststart", "%s.mp4" % base)
    if not gif:
        print(base.name, flush=True)
        return
    run(*source, "-filter_complex", "fps=%d,scale=%d:-2:flags=lanczos,hqdn3d=5:4:12:12,split[a][b];[a]palettegen=stats_mode=full:max_colors=112[p];"
        "[b][p]paletteuse=dither=none:diff_mode=rectangle" % (FPS // 2, 640 if ending else WIDTH), "%s.gif" % base)
    size = lambda e: Path(str(base) + e).stat().st_size / 1e6
    print("%s: %d frames, %.1f s, %d sounds, gif %.1f MB, mp4 %.1f MB" % (base.name, count, seconds, len(labels), size(".gif"), size(".mp4")), flush=True)


if __name__ == "__main__":
    for c in sys.argv[2:]:
        make(c, ROOT / "build/portal-runs" / c / "neoforge-26.1.2", Path(sys.argv[1]))
