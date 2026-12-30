#!/usr/bin/env python3
"""
Procedural cinematic SFX & ambient BGM stem generator for Demo 1: Aakhiri Station.
Uses pure Python stdlib (wave, math, random, struct) + FFmpeg filtering — zero
copyrighted external files and zero extra Python dependencies.
"""

from pathlib import Path
import math
import random
import struct
import subprocess

SAMPLE_RATE = 24000


def _write_wav(path: Path, samples: list[float], sample_rate: int = SAMPLE_RATE) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    peak = max((abs(s) for s in samples), default=1.0) or 1.0
    norm = 0.88 / peak if peak > 0.88 else 1.0
    pcm = bytearray(len(samples) * 2)
    for i, s in enumerate(samples):
        val = max(-1.0, min(1.0, s * norm))
        struct.pack_into("<h", pcm, i * 2, int(val * 32767))
    with path.open("wb") as f:
        import wave
        with wave.open(f, "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(sample_rate)
            wf.writeframes(bytes(pcm))


def _run_ffmpeg(cmd: list[str]) -> None:
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def gen_rain(out: Path, duration: float = 20.0) -> None:
    raw = out.with_suffix(".raw.wav")
    n = int(SAMPLE_RATE * duration)
    rng = random.Random(101)
    # Layered pink-ish rain bed + subtle gust modulation + occasional droplet crackle
    b0 = b1 = b2 = 0.0
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        white = rng.uniform(-1.0, 1.0)
        b0 = 0.997 * b0 + white * 0.029
        b1 = 0.985 * b1 + white * 0.032
        b2 = 0.950 * b2 + white * 0.048
        pink = b0 + b1 + b2 + white * 0.09
        gust = 0.78 + 0.22 * math.sin(2.0 * math.pi * t / 7.5) * math.sin(2.0 * math.pi * t / 13.0)
        drop = 0.0
        if rng.random() < 0.0025:
            drop = rng.uniform(0.15, 0.35)
        samples[i] = (pink * 0.65 + drop) * gust
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "highpass=f=220,lowpass=f=4800,equalizer=f=1200:width_type=o:width=1.8:g=-2,volume=0.85",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_wind(out: Path, duration: float = 20.0) -> None:
    raw = out.with_suffix(".raw.wav")
    n = int(SAMPLE_RATE * duration)
    rng = random.Random(202)
    lp = 0.0
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        swell = 0.35 + 0.65 * (0.5 + 0.5 * math.sin(2 * math.pi * t / 6.3)) ** 1.7
        white = rng.uniform(-1.0, 1.0)
        cutoff = 0.04 + 0.035 * math.sin(2 * math.pi * t / 4.2)
        lp += cutoff * (white - lp)
        samples[i] = lp * swell * 1.4
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "bandpass=f=320:width_type=o:width=1.6,aecho=0.8:0.85:180:0.25,volume=1.3",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_train_chug(out: Path, duration: float = 16.0) -> None:
    raw = out.with_suffix(".raw.wav")
    n = int(SAMPLE_RATE * duration)
    rng = random.Random(303)
    lp = 0.0
    samples = [0.0] * n
    cycle = 0.92  # Indian broad-gauge rail-joint cadence
    beat_offsets = (0.0, 0.14, 0.42, 0.56)
    for i in range(n):
        t = i / SAMPLE_RATE
        white = rng.uniform(-1.0, 1.0)
        lp += 0.06 * (white - lp)
        # Continuous carriage rumble
        rumble = lp * 0.45 + 0.18 * math.sin(2 * math.pi * 46 * t) + 0.10 * math.sin(2 * math.pi * 68 * t)
        # Rhythmic "dak-dak... dak-dak" rail joint hits
        phase = t % cycle
        hit = 0.0
        for off in beat_offsets:
            d = phase - off
            if 0.0 <= d < 0.075:
                env = math.exp(-d * 52.0)
                hit += env * (0.65 * math.sin(2 * math.pi * 110 * d) + 0.55 * white)
        samples[i] = rumble + hit * 0.72
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=950,equalizer=f=95:width_type=o:width=1.5:g=4.0,volume=1.1",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_suspense_drone(out: Path, duration: float = 24.0) -> None:
    n = int(SAMPLE_RATE * duration)
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        lfo = 0.65 + 0.35 * math.sin(2 * math.pi * t / 8.0)
        lfo2 = 0.55 + 0.45 * math.sin(2 * math.pi * t / 12.0 + 1.1)
        # Dark C-minor cinematic drone
        c2 = math.sin(2 * math.pi * 65.41 * t)
        c2_det = math.sin(2 * math.pi * 66.05 * t)
        g2 = math.sin(2 * math.pi * 98.00 * t) * 0.45
        eb3 = math.sin(2 * math.pi * 155.56 * t) * 0.25 * lfo2
        shimmer = math.sin(2 * math.pi * 233.08 * t) * 0.08 * lfo
        samples[i] = (c2 * 0.48 + c2_det * 0.30 + g2 + eb3 + shimmer) * lfo
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=680,aecho=0.8:0.9:320|640:0.35|0.18,volume=0.85",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_tension_pulse(out: Path, duration: float = 20.0) -> None:
    n = int(SAMPLE_RATE * duration)
    samples = [0.0] * n
    beat_sec = 0.78
    for i in range(n):
        t = i / SAMPLE_RATE
        drone = 0.28 * math.sin(2 * math.pi * 55.0 * t) + 0.16 * math.sin(2 * math.pi * 82.41 * t)
        eerie = 0.12 * math.sin(2 * math.pi * 220.0 * t + 0.4 * math.sin(2 * math.pi * 0.5 * t))
        p = t % beat_sec
        pulse = 0.0
        if p < 0.24:
            pulse = math.exp(-p * 14.0) * math.sin(2 * math.pi * (72 - 38 * p) * p) * 0.75
        elif 0.24 <= p < 0.42:
            d = p - 0.24
            pulse = math.exp(-d * 18.0) * math.sin(2 * math.pi * (62 - 30 * d) * d) * 0.42
        samples[i] = drone + eerie + pulse
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=540,aecho=0.8:0.85:220:0.24,volume=0.9",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_clock_tick(out: Path, duration: float = 12.0) -> None:
    n = int(SAMPLE_RATE * duration)
    samples = [0.0] * n
    rng = random.Random(404)
    for sec in range(int(duration)):
        start = int(sec * SAMPLE_RATE)
        freq = 1650.0 if sec % 2 == 0 else 1280.0
        for j in range(int(0.055 * SAMPLE_RATE)):
            idx = start + j
            if idx >= n:
                break
            d = j / SAMPLE_RATE
            env = math.exp(-d * 95.0)
            samples[idx] = env * (0.7 * math.sin(2 * math.pi * freq * d) + 0.4 * rng.uniform(-1, 1))
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "highpass=f=420,aecho=0.8:0.88:95:0.22,volume=0.95",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_train_horn(out: Path) -> None:
    dur = 2.6
    n = int(SAMPLE_RATE * dur)
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = min(1.0, t / 0.14) * (1.0 if t < 1.55 else max(0.0, 1.0 - (t - 1.55) / 1.05))
        # Indian locomotive dual-chime horn (D3 + F#3 harmonics)
        s = (
            0.50 * math.sin(2 * math.pi * 146.8 * t) +
            0.25 * math.sin(2 * math.pi * 293.6 * t) +
            0.12 * math.sin(2 * math.pi * 440.4 * t) +
            0.42 * math.sin(2 * math.pi * 185.0 * t) +
            0.18 * math.sin(2 * math.pi * 370.0 * t)
        )
        samples[i] = math.tanh(s * 1.15) * env * 0.72
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=1800,aecho=0.8:0.9:260|540:0.42|0.20,volume=0.9",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_train_halt(out: Path) -> None:
    dur = 2.8
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(505)
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = min(1.0, t / 0.12) * max(0.0, 1.0 - t / dur)
        # Descending metallic brake screech
        f1 = 2300.0 - 950.0 * (t / dur)
        f2 = 2850.0 - 1150.0 * (t / dur)
        screech = (math.sin(2 * math.pi * f1 * t) * 0.25 + math.sin(2 * math.pi * f2 * t) * 0.18) * env
        # Low iron clank jolt near end
        jolt = 0.0
        if 1.9 <= t < 2.45:
            d = t - 1.9
            jolt = math.exp(-d * 9.0) * (0.75 * math.sin(2 * math.pi * 68 * d) + 0.45 * rng.uniform(-1, 1))
        hiss = rng.uniform(-1, 1) * 0.20 * env
        samples[i] = screech + hiss + jolt
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "bandpass=f=1350:width_type=o:width=2.8,aecho=0.8:0.85:110:0.25,volume=0.85",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_thunder(out: Path) -> None:
    dur = 3.8
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(606)
    lp = 0.0
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.18)
        decay = math.exp(-t * 0.85)
        ripple = 0.65 + 0.35 * math.sin(2 * math.pi * 3.1 * t)
        white = rng.uniform(-1.0, 1.0)
        lp += 0.025 * (white - lp)
        crack = (rng.uniform(-1, 1) * math.exp(-t * 8.0) * 0.35) if t < 0.3 else 0.0
        samples[i] = (lp * 2.2 * attack * decay * ripple) + crack
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=360,aecho=0.8:0.9:350|720:0.45|0.25,volume=1.35",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_station_bell(out: Path) -> None:
    dur = 3.4
    n = int(SAMPLE_RATE * dur)
    samples = [0.0] * n
    partials = [(620, 1.0, 1.1), (1248, 0.55, 1.9), (1862, 0.32, 2.7), (2610, 0.18, 3.6)]
    for hit_t in (0.0, 0.85):
        for i in range(int(hit_t * SAMPLE_RATE), n):
            d = (i / SAMPLE_RATE) - hit_t
            val = sum(amp * math.exp(-d * dec) * math.sin(2 * math.pi * freq * d) for freq, amp, dec in partials)
            samples[i] += val * 0.48
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "aecho=0.8:0.92:240|510|820:0.38|0.22|0.12,volume=0.88",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_footsteps(out: Path) -> None:
    dur = 2.4
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(707)
    samples = [0.0] * n
    for step_t in (0.05, 0.58, 1.12, 1.65):
        start = int(step_t * SAMPLE_RATE)
        for j in range(int(0.16 * SAMPLE_RATE)):
            idx = start + j
            if idx >= n:
                break
            d = j / SAMPLE_RATE
            env = math.sin(math.pi * d / 0.16) * math.exp(-d * 10.0)
            gravel = rng.uniform(-1, 1) * env * 0.65
            thud = math.sin(2 * math.pi * 88 * d) * math.exp(-d * 28.0) * 0.55
            samples[idx] += gravel + thud
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "highpass=f=180,lowpass=f=3200,aecho=0.8:0.8:80:0.18,volume=0.95",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_door_creak(out: Path) -> None:
    dur = 1.6
    n = int(SAMPLE_RATE * dur)
    samples = [0.0] * n
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.sin(math.pi * t / dur)
        freq = 165.0 + 75.0 * math.sin(2 * math.pi * 1.4 * t) + 18.0 * math.sin(2 * math.pi * 19.0 * t)
        phase += 2 * math.pi * freq / SAMPLE_RATE
        saw = (phase % (2 * math.pi)) / math.pi - 1.0
        samples[i] = saw * env * 0.45
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "bandpass=f=420:width_type=o:width=1.4,aecho=0.8:0.88:120:0.25,volume=0.85",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_pa_chime(out: Path) -> None:
    # Classic Indian Railways 3-note chime: G4 - B4 - D5 -> gentle fade
    dur = 1.8
    n = int(SAMPLE_RATE * dur)
    samples = [0.0] * n
    notes = [(0.0, 523.25), (0.34, 659.25), (0.68, 783.99)]
    for start_t, freq in notes:
        for i in range(int(start_t * SAMPLE_RATE), n):
            d = (i / SAMPLE_RATE) - start_t
            env = min(1.0, d / 0.015) * math.exp(-d * 3.4)
            samples[i] += env * (0.7 * math.sin(2 * math.pi * freq * d) + 0.25 * math.sin(2 * math.pi * freq * 2 * d))
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "highpass=f=350,lowpass=f=2800,aecho=0.8:0.9:190|380:0.35|0.20,volume=0.85",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_heartbeat(out: Path) -> None:
    dur = 1.9
    n = int(SAMPLE_RATE * dur)
    samples = [0.0] * n
    for beat in (0.05, 0.30, 0.95, 1.20):
        amp = 0.95 if beat in (0.05, 0.95) else 0.58
        start = int(beat * SAMPLE_RATE)
        for j in range(int(0.22 * SAMPLE_RATE)):
            idx = start + j
            if idx >= n:
                break
            d = j / SAMPLE_RATE
            samples[idx] += amp * math.exp(-d * 18.0) * math.sin(2 * math.pi * (68 - 34 * d) * d)
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=180,volume=1.35",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_clock_stop(out: Path) -> None:
    dur = 2.8
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(808)
    samples = [0.0] * n
    for hit_t, freq, amp in ((0.1, 1550, 0.7), (0.95, 1180, 0.65), (1.95, 420, 0.9)):
        start = int(hit_t * SAMPLE_RATE)
        for j in range(int(0.09 * SAMPLE_RATE)):
            idx = start + j
            if idx >= n:
                break
            d = j / SAMPLE_RATE
            env = math.exp(-d * (75.0 if freq > 800 else 36.0))
            samples[idx] += env * amp * (0.7 * math.sin(2 * math.pi * freq * d) + 0.4 * rng.uniform(-1, 1))
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "aecho=0.8:0.88:140:0.25,volume=0.95",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_signal_lever(out: Path) -> None:
    dur = 1.5
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(909)
    samples = [0.0] * n
    for hit_t, f, dec in ((0.1, 210, 14.0), (0.48, 340, 11.0), (0.88, 130, 8.0)):
        start = int(hit_t * SAMPLE_RATE)
        for j in range(int(0.35 * SAMPLE_RATE)):
            idx = start + j
            if idx >= n:
                break
            d = j / SAMPLE_RATE
            env = math.exp(-d * dec)
            samples[idx] += env * (0.65 * math.sin(2 * math.pi * f * d) + 0.55 * rng.uniform(-1, 1))
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "aecho=0.8:0.85:90|180:0.25|0.15,volume=0.95",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def gen_bridge_collapse(out: Path) -> None:
    dur = 3.6
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(999)
    lp = 0.0
    samples = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        white = rng.uniform(-1.0, 1.0)
        lp += 0.035 * (white - lp)
        env = min(1.0, t / 0.15) * math.exp(-t * 0.65)
        crash = math.exp(-t * 3.5) * white * 0.55
        roar = lp * 2.4 * env
        samples[i] = roar + crash * 0.45
    raw = out.with_suffix(".raw.wav")
    _write_wav(raw, samples)
    _run_ffmpeg([
        "ffmpeg", "-y", "-i", str(raw),
        "-af", "lowpass=f=720,aecho=0.8:0.9:320|640:0.4|0.22,volume=1.15",
        "-ar", str(SAMPLE_RATE), "-ac", "1", str(out)
    ])
    raw.unlink(missing_ok=True)


def ensure_all_sfx(sfx_dir: Path) -> dict[str, Path]:
    sfx_dir.mkdir(parents=True, exist_ok=True)
    builders = {
        "rain": gen_rain,
        "wind": gen_wind,
        "train_chug": gen_train_chug,
        "suspense_drone": gen_suspense_drone,
        "tension_pulse": gen_tension_pulse,
        "clock_tick": gen_clock_tick,
        "train_horn": gen_train_horn,
        "train_halt": gen_train_halt,
        "thunder": gen_thunder,
        "station_bell": gen_station_bell,
        "footsteps": gen_footsteps,
        "door_creak": gen_door_creak,
        "pa_chime": gen_pa_chime,
        "heartbeat": gen_heartbeat,
        "clock_stop": gen_clock_stop,
        "signal_lever": gen_signal_lever,
        "bridge_collapse": gen_bridge_collapse,
    }
    paths: dict[str, Path] = {}
    for name, fn in builders.items():
        target = sfx_dir / f"{name}.wav"
        if not target.exists():
            print(f"  [SFX] Synthesizing {name}.wav ...")
            fn(target)
        paths[name] = target
    return paths


if __name__ == "__main__":
    ensure_all_sfx(Path(__file__).resolve().parent / ".cache" / "sfx")
    print("All SFX stems generated.")
