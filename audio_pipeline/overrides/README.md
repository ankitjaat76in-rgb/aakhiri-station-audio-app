# Custom Voice Clip Overrides (Zero Code Change)

Drop pre-recorded or premium neural voice clips (from **ElevenLabs**, **Sarvam AI**, **Cartesia**, or studio actors) into this folder using the naming pattern:

```
audio_pipeline/overrides/part_XX/line_YYY.mp3
```

For example:
- `audio_pipeline/overrides/part_01/line_001.mp3` replaces line 1 of Part 1 (`"Gumnaam Signal"`).
- `audio_pipeline/overrides/part_04/line_006.mp3` replaces line 6 of Part 4 (Station Master).

When you run `python3 audio_pipeline/generate_audio.py`, the pipeline automatically detects any matching `.mp3`, `.wav`, `.m4a`, or `.opus` override file, applies the character's acoustic FX (like PA echo for Announcement or room reverb for Station Master if `apply_fx_to_override` is enabled), and mixes it into the final master with full SFX/BGM auto-ducking.

You can also fill in `external_hooks` inside `audio_pipeline/voices.json` to keep track of your ElevenLabs/Sarvam/Cartesia voice IDs.
