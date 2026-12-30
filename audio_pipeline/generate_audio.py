#!/usr/bin/env python3
"""
Demo 1: Aakhiri Station — Multi-Character Indian Neural Voice & Cinematic Audio Mixer.

Features:
1. Uses authentic Indian neural voices via edge-tts (hi-IN-MadhurNeural, hi-IN-SwaraNeural)
   configured in audio_pipeline/voices.json.
2. Zero-code override hook: drop ElevenLabs / Sarvam AI / Cartesia .mp3/.wav clips into
   audio_pipeline/overrides/part_XX/line_YYY.mp3 and they automatically replace edge-tts.
3. Applies character-specific FFmpeg acoustic processing (warmth for Narrator, youthful
   presence for Aarav, crisp clarity for Meera, eerie room reverb for Station Master,
   authentic Indian railway PA loudspeaker bandpass + echo for Announcement).
4. Splices natural human pauses (400ms–1200ms) and discrete SFX cues (horn, brakes,
   thunder, station bell, footsteps, door creak, PA chime, clock stop, lever, collapse).
5. Layers continuous ambient beds (rain, moving train, wind, suspense drone, tension pulse)
   with FFmpeg sidechaincompress auto-ducking so voice stays crystal-clear at 100% and
   SFX/BGM sit atmospherically at ~20–30%.
6. Exports compressed MP3s directly into app/src/main/assets/audio/ and writes catalog.json
   with exact millisecond durations, character cast lists, summaries, and waveform peaks!
"""

from __future__ import annotations

import asyncio
import json
import math
import shutil
import struct
import subprocess
import sys
import wave
from pathlib import Path

import edge_tts

from sfx_generator import SAMPLE_RATE, ensure_all_sfx

PIPELINE_DIR = Path(__file__).resolve().parent
ROOT_DIR = PIPELINE_DIR.parent
CACHE_DIR = PIPELINE_DIR / ".cache"
SCRIPTS_DIR = PIPELINE_DIR / "scripts"
VOICES_PATH = PIPELINE_DIR / "voices.json"


def run_cmd(cmd: list[str]) -> None:
    proc = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    if proc.returncode != 0:
        raise RuntimeError(f"Command failed ({proc.returncode}): {' '.join(cmd)}\n{proc.stderr[-1200:]}")


def probe_duration_ms(path: Path) -> int:
    proc = subprocess.run(
        [
            "ffprobe", "-v", "error",
            "-show_entries", "format=duration",
            "-of", "default=noprint_wrappers=1:nokey=1",
            str(path),
        ],
        capture_output=True, text=True, check=True,
    )
    return int(round(float(proc.stdout.strip()) * 1000))


def compute_waveform_peaks(wav_path: Path, buckets: int = 44) -> list[float]:
    """Compute normalized visual waveform peak bars for the app's UI scrubber."""
    with wave.open(str(wav_path), "rb") as wf:
        frames = wf.readframes(wf.getnframes())
        samples = struct.unpack(f"<{len(frames) // 2}h", frames)
    if not samples:
        return [0.2] * buckets
    chunk_size = max(1, len(samples) // buckets)
    peaks = []
    for i in range(buckets):
        chunk = samples[i * chunk_size:(i + 1) * chunk_size]
        if not chunk:
            peaks.append(0.15)
        else:
            rms = math.sqrt(sum(s * s for s in chunk) / len(chunk)) / 32768.0
            peaks.append(rms)
    max_p = max(peaks) or 1.0
    return [round(max(0.12, min(1.0, p / max_p)), 3) for p in peaks]


def make_silence(out_wav: Path, duration_ms: int) -> None:
    dur_s = max(0.05, duration_ms / 1000.0)
    run_cmd([
        "ffmpeg", "-y",
        "-f", "lavfi", "-i", f"anullsrc=r={SAMPLE_RATE}:cl=mono",
        "-t", f"{dur_s:.3f}",
        str(out_wav),
    ])


def find_override_clip(override_dir: Path, part_id: str, line_id: str) -> Path | None:
    for ext in (".mp3", ".wav", ".m4a", ".opus", ".ogg"):
        candidate = override_dir / part_id / f"{line_id}{ext}"
        if candidate.exists():
            return candidate
    return None


async def synthesize_edge_tts(
    text: str,
    voice: str,
    pitch: str,
    rate: str,
    volume: str,
    out_mp3: Path,
    retries: int = 4,
) -> None:
    last_err: Exception | None = None
    for attempt in range(1, retries + 1):
        try:
            communicate = edge_tts.Communicate(
                text=text,
                voice=voice,
                rate=rate,
                volume=volume,
                pitch=pitch,
            )
            await communicate.save(str(out_mp3))
            if out_mp3.exists() and out_mp3.stat().st_size > 200:
                return
            raise RuntimeError("Generated empty MP3")
        except Exception as exc:
            last_err = exc
            wait = 1.5 * attempt
            print(f"    [retry {attempt}/{retries}] edge-tts hiccup ({exc}); waiting {wait:.1f}s...")
            await asyncio.sleep(wait)
    raise RuntimeError(f"edge-tts failed after {retries} attempts for '{text[:40]}...': {last_err}")


def process_voice_clip(src: Path, dst_wav: Path, ffmpeg_fx: str) -> None:
    af_chain = []
    if ffmpeg_fx:
        af_chain.append(ffmpeg_fx)
    # Trim tiny edge-tts trailing dead space gently while preserving natural breath
    af_chain.append("silenceremove=start_periods=1:start_threshold=-46dB:start_silence=0.05")
    af_chain.append("aresample=24000")
    af_chain.append("loudnorm=I=-16:TP=-1.5:LRA=9")
    run_cmd([
        "ffmpeg", "-y", "-i", str(src),
        "-af", ",".join(af_chain),
        "-ar", str(SAMPLE_RATE), "-ac", "1",
        str(dst_wav),
    ])


def concat_wavs(wavs: list[Path], out_wav: Path) -> None:
    list_file = out_wav.with_suffix(".concat.txt")
    with list_file.open("w", encoding="utf-8") as f:
        for w in wavs:
            safe = str(w).replace("'", "'\\''")
            f.write(f"file '{safe}'\n")
    run_cmd([
        "ffmpeg", "-y", "-f", "concat", "-safe", "0",
        "-i", str(list_file),
        "-ar", str(SAMPLE_RATE), "-ac", "1",
        str(out_wav),
    ])
    list_file.unlink(missing_ok=True)


def build_ambient_bed(
    beds: list[dict],
    total_dur_s: float,
    sfx_map: dict[str, Path],
    out_wav: Path,
) -> None:
    if not beds:
        make_silence(out_wav, int(total_dur_s * 1000))
        return

    inputs: list[str] = []
    filters: list[str] = []
    mix_labels: list[str] = []

    for idx, bed in enumerate(beds):
        stem = sfx_map[bed["name"]]
        vol = float(bed.get("volume", 0.22))
        fade_in_at = float(bed.get("fade_in_at", 0.0))
        fade_out_at = bed.get("fade_out_at")

        inputs += ["-stream_loop", "-1", "-i", str(stem)]
        chain = [f"atrim=0:{total_dur_s:.3f}", "asetpts=PTS-STARTPTS", f"volume={vol:.3f}"]

        if fade_in_at > 0:
            chain.append(f"afade=t=in:st={fade_in_at:.2f}:d=3.0")
        else:
            chain.append("afade=t=in:st=0:d=1.2")

        if fade_out_at is not None and float(fade_out_at) < total_dur_s:
            chain.append(f"afade=t=out:st={float(fade_out_at):.2f}:d=3.5")
        else:
            out_st = max(0.0, total_dur_s - 2.0)
            chain.append(f"afade=t=out:st={out_st:.2f}:d=2.0")

        label = f"b{idx}"
        filters.append(f"[{idx}:a]{','.join(chain)}[{label}]")
        mix_labels.append(f"[{label}]")

    if len(mix_labels) == 1:
        filter_str = f"{filters[0]};[b0]aresample={SAMPLE_RATE}[bed]"
    else:
        filter_str = (
            ";".join(filters)
            + f";{''.join(mix_labels)}amix=inputs={len(mix_labels)}:normalize=0:dropout_transition=0,"
            + f"aresample={SAMPLE_RATE}[bed]"
        )

    run_cmd([
        "ffmpeg", "-y", *inputs,
        "-filter_complex", filter_str,
        "-map", "[bed]",
        "-ar", str(SAMPLE_RATE), "-ac", "1",
        str(out_wav),
    ])


def mix_with_auto_ducking(
    voice_wav: Path,
    bed_wav: Path,
    mix_cfg: dict,
    out_wav: Path,
    out_mp3: Path,
    audio_fmt: dict,
) -> None:
    voice_vol = float(mix_cfg.get("voice_volume", 1.0))
    ratio = float(mix_cfg.get("duck_ratio", 5.0))
    threshold = float(mix_cfg.get("duck_threshold", 0.035))
    attack = int(mix_cfg.get("duck_attack_ms", 40))
    release = int(mix_cfg.get("duck_release_ms", 380))
    target_lufs = float(mix_cfg.get("target_lufs", -16.0))

    # Voice stays crisp at 100%; ambient bed auto-ducks smoothly underneath speech
    # and swells back up atmospherically during pauses and intro/outro SFX!
    fc = (
        f"[0:a]volume={voice_vol:.2f},asplit=2[v_main][v_sc];"
        f"[1:a][v_sc]sidechaincompress=threshold={threshold}:ratio={ratio}:attack={attack}:release={release}:makeup=1[bed_ducked];"
        f"[v_main][bed_ducked]amix=inputs=2:duration=first:normalize=0,"
        f"loudnorm=I={target_lufs}:TP=-1.2:LRA=11,"
        f"aresample={SAMPLE_RATE}[master]"
    )

    run_cmd([
        "ffmpeg", "-y",
        "-i", str(voice_wav),
        "-i", str(bed_wav),
        "-filter_complex", fc,
        "-map", "[master]",
        "-ar", str(SAMPLE_RATE), "-ac", "1",
        str(out_wav),
    ])

    run_cmd([
        "ffmpeg", "-y", "-i", str(out_wav),
        "-codec:a", audio_fmt.get("codec", "libmp3lame"),
        "-b:a", audio_fmt.get("bitrate", "64k"),
        "-ar", str(audio_fmt.get("sample_rate", SAMPLE_RATE)),
        "-ac", str(audio_fmt.get("channels", 1)),
        str(out_mp3),
    ])


def scale_sfx_cue(src_wav: Path, dst_wav: Path, volume: float) -> None:
    run_cmd([
        "ffmpeg", "-y", "-i", str(src_wav),
        "-af", f"volume={volume:.2f},aresample={SAMPLE_RATE}",
        "-ar", str(SAMPLE_RATE), "-ac", "1",
        str(dst_wav),
    ])


async def generate_part(
    script_path: Path,
    cfg: dict,
    sfx_map: dict[str, Path],
    output_dir: Path,
    override_dir: Path,
    force: bool = False,
) -> dict:
    script = json.loads(script_path.read_text(encoding="utf-8"))
    part_id = script["id"]
    part_num = int(script["part_number"])
    part_cache = CACHE_DIR / part_id
    part_cache.mkdir(parents=True, exist_ok=True)
    final_mp3 = output_dir / f"{part_id}.mp3"

    characters_cfg = cfg["characters"]
    mix_cfg = cfg["mix_settings"]
    sfx_cue_vol = float(mix_cfg.get("sfx_cue_volume", 0.36))

    print(f"\n=== Part {part_num}: {script['title']} ({part_id}) ===")

    # Pre-scale SFX cues into cache once per part
    segments: list[Path] = []
    used_characters: list[str] = []

    def add_sfx(name: str, vol_scale: float = 1.0) -> None:
        if name not in sfx_map:
            return
        cue_wav = part_cache / f"cue_{len(segments):03d}_{name}.wav"
        scale_sfx_cue(sfx_map[name], cue_wav, min(0.85, sfx_cue_vol * vol_scale))
        segments.append(cue_wav)

    # Atmospheric opening beat
    intro_sil = part_cache / "intro_sil.wav"
    make_silence(intro_sil, 900)
    segments.append(intro_sil)
    for sfx_name in script.get("intro_sfx", []):
        add_sfx(sfx_name, 0.95)

    for line in script["lines"]:
        line_id = line["id"]
        char_key = line["character"]
        if char_key not in used_characters:
            used_characters.append(char_key)
        c_cfg = characters_cfg[char_key]

        if line.get("sfx_before"):
            add_sfx(line["sfx_before"], 1.15)
            gap = part_cache / f"{line_id}_pre.wav"
            make_silence(gap, 180)
            segments.append(gap)

        override_file = find_override_clip(override_dir, part_id, line_id)
        raw_mp3 = part_cache / f"{line_id}_raw.mp3"
        fx_wav = part_cache / f"{line_id}_fx.wav"

        if override_file is not None:
            print(f"  [{line_id}] {char_key} -> OVERRIDE ({override_file.name})")
            src_clip = override_file
        else:
            if force or not raw_mp3.exists() or raw_mp3.stat().st_size < 200:
                print(f"  [{line_id}] {char_key} ({c_cfg['voice']} {c_cfg['pitch']} {c_cfg['rate']})")
                await synthesize_edge_tts(
                    text=line["tts_text"],
                    voice=c_cfg["voice"],
                    pitch=c_cfg["pitch"],
                    rate=c_cfg["rate"],
                    volume=c_cfg.get("volume", "+0%"),
                    out_mp3=raw_mp3,
                )
            src_clip = raw_mp3

        process_voice_clip(src_clip, fx_wav, c_cfg.get("ffmpeg_fx", ""))
        segments.append(fx_wav)

        if line.get("sfx_after"):
            gap = part_cache / f"{line_id}_post.wav"
            make_silence(gap, 160)
            segments.append(gap)
            add_sfx(line["sfx_after"], 1.18)

        pause_ms = int(line.get("pause_after_ms", 550))
        sil_wav = part_cache / f"{line_id}_sil.wav"
        make_silence(sil_wav, pause_ms)
        segments.append(sil_wav)

    # Outro atmospheric cliffhanger cues
    for sfx_name in script.get("outro_sfx", []):
        add_sfx(sfx_name, 1.05)
    outro_sil = part_cache / "outro_sil.wav"
    make_silence(outro_sil, 1300)
    segments.append(outro_sil)

    voice_track = part_cache / "voice_track.wav"
    concat_wavs(segments, voice_track)
    total_dur_s = probe_duration_ms(voice_track) / 1000.0

    bed_track = part_cache / "ambient_bed.wav"
    build_ambient_bed(script.get("ambient_beds", []), total_dur_s, sfx_map, bed_track)

    master_wav = part_cache / "master.wav"
    mix_with_auto_ducking(
        voice_wav=voice_track,
        bed_wav=bed_track,
        mix_cfg=mix_cfg,
        out_wav=master_wav,
        out_mp3=final_mp3,
        audio_fmt=cfg.get("audio_format", {}),
    )

    duration_ms = probe_duration_ms(final_mp3)
    waveform = compute_waveform_peaks(master_wav, buckets=44)
    size_kb = final_mp3.stat().st_size // 1024
    print(f"  -> Master ready: {final_mp3.name} ({duration_ms/1000:.1f}s, {size_kb} KB)")

    return {
        "id": part_id,
        "part_number": part_num,
        "title": script["title"],
        "summary": script["summary"],
        "asset_path": f"audio/{final_mp3.name}",
        "duration_ms": duration_ms,
        "characters": used_characters,
        "waveform": waveform,
        "preview_lines": [
            {
                "character": l["character"],
                "text": l["display_text"],
            }
            for l in script["lines"][:4]
        ],
    }


async def main() -> None:
    force = "--force" in sys.argv
    cfg = json.loads(VOICES_PATH.read_text(encoding="utf-8"))
    output_dir = ROOT_DIR / cfg["output_dir"]
    override_dir = ROOT_DIR / cfg["override_dir"]
    output_dir.mkdir(parents=True, exist_ok=True)

    print("1) Preparing procedural SFX & ambient stems...")
    sfx_map = ensure_all_sfx(CACHE_DIR / "sfx")

    script_files = sorted(SCRIPTS_DIR.glob("part_*.json"))
    if not script_files:
        raise SystemExit(f"No scripts found in {SCRIPTS_DIR}")

    print(f"2) Generating {len(script_files)} cinematic Hindi/Hinglish episodes...")
    episodes = []
    for sp in script_files:
        meta = await generate_part(
            script_path=sp,
            cfg=cfg,
            sfx_map=sfx_map,
            output_dir=output_dir,
            override_dir=override_dir,
            force=force,
        )
        episodes.append(meta)

    total_ms = sum(e["duration_ms"] for e in episodes)
    catalog = {
        "series_id": cfg["series_id"],
        "title": cfg["title"],
        "hindi_title": cfg["hindi_title"],
        "genre": cfg["genre"],
        "language": cfg["language"],
        "rating": 4.9,
        "listeners": "12K",
        "tags": ["Indian Audio Drama", "Multi-Voice Cast", "Real SFX"],
        "description": (
            "An overnight express train halts at an abandoned station missing from every map. "
            "With only 10 minutes before departure at 2:15 AM, Aarav and Meera must uncover why "
            "the mysterious station master knows their names—before Andheri Puliya claims another train."
        ),
        "total_duration_ms": total_ms,
        "characters": {
            k: {
                "display_name": v["display_name"],
                "label": v["label"],
                "role": v["role"],
                "color": v["color"],
            }
            for k, v in cfg["characters"].items()
        },
        "episodes": episodes,
    }

    catalog_path = output_dir / "catalog.json"
    catalog_path.write_text(json.dumps(catalog, ensure_ascii=False, indent=2), encoding="utf-8")

    # Copy manifest reference into audio_pipeline/scripts/ too
    shutil.copy2(catalog_path, SCRIPTS_DIR / "series_manifest.json")

    total_mb = sum(p.stat().st_size for p in output_dir.glob("*.mp3")) / (1024 * 1024)
    print(f"\nDONE! Generated {len(episodes)} episodes | Total duration: {total_ms/60000:.2f} min | Size: {total_mb:.2f} MB")
    print(f"Catalog written to: {catalog_path}")


if __name__ == "__main__":
    asyncio.run(main())
