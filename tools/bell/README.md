`make_bell.py` synthesises Clean's own sounds with the standard library only: the five a rest can end with (a deep bell,
a gong, a soft two-note tone, a wood block and the bright boxing-ring bell: inharmonic partials with detuned twins, a noise
burst for the strike, exponential decays), a soft two-note chime for a PR, and (2026-11-30) Soft bell, Boxing bell, Glass ping, Marimba and Two-note rise for a rest and Rising triad, Warm chord and Bright flourish (`finish_*.wav`) for a finished workout, all by additive synthesis.
Run `python tools/bell/make_bell.py` to write `bell.wav`, `bell_deep.wav`, `gong.wav`, `tone_soft.wav`, `wood_block.wav` and
`chime.wav` (and the new ones) into `app/src/main/res/raw`. No audio is downloaded or copied.
