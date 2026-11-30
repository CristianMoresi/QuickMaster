# The saturation stage and its analog models

The first card of Clip, Saturation, takes exactly as many decibels off the
song's peaks as its one knob says. What does it is chosen in its menu:

| Entry | What it is | How the amount is reached |
|---|---|---|
| Soft clip: Sine, Tanh, Golden knee | DSPark's memoryless curves | Closed form against the song's peak (unchanged from earlier versions) |
| Tube preamp | One 12AX7 stage solved as a circuit, the supply's sag, the Bassman tone stack at its reference (flattened), no cabinet | Solved drive |
| Transformer | The Saturation effect's core saturation: the low end saturates before the top | Solved drive |
| Multi-stage | The Saturation effect's tube, tape and transformer in series | Solved drive |
| Tape machine | A reel-to-reel machine, AC-biased Jiles-Atherton core, in one of six alignments | Solved drive |

Hard clipping is the Hard-Clip card's, next to it. All analog models run fully
wet, with their oversampling chosen from the rate they run at (an oversampled
chain lowers it), nothing random, and second-order antialiasing where the model
has it. Zero is a bit-exact bypass for every entry.

## What the amount means

A memoryless curve takes the most off the song's loudest sample and less off
every quieter one, so "the peak loses X dB" and "no moment loses more than X
dB" say the same. An analog model differs in two ways, both measured on By Now,
a finished, limited master:

1. **Its own colour moves the peaks.** A model's equalization, filters and
   phase change a song's peaks before anything saturates: the linear response
   of the tape alignments raises the crest of By Now by 1.4 to 1.9 dB, the
   preamp's by 1.4 dB. That is colour, not clipping, so the reduction is
   measured against the model's **linear response**: the same model at its
   least drive with the song 40 dB below its alignment, brought to the song's
   loudness.
2. **Memory spreads the saturation unevenly.** A tape's record pre-emphasis
   saturates bright transients first, and the preamp's sag and the tape's
   compression act on whole phrases. At the drive where By Now's loud peaks
   lose 2.2 dB through 15 ips Master, its most saturated transient loses 8 dB.

Each moment is a hop of 1024 frames whose peak is compared with the same hop
of the linear response, as the stage's meter does. The song's **loud peaks**
are the hops of the linear response within 2 dB of its peak (at least its 32
loudest), and the amount is **what nine in ten of them lose at most**. That
is what a curve's loud peaks lose about, too: with the sine knee at 3 dB, By
Now's loud peaks lose 2.3 dB (median) to 2.7 dB (nine in ten), and with every
analog model at 3 dB they lose 1.6 to 2.4 dB (median) to 3 dB (nine in ten).
A few bright transients lose more through a model with memory (up to about
three times the amount through the tape alignments), and the meter shows
them deeper. Hops more than 60 dB below the linear response's peak are not
measured: nothing saturates there.

A single moment cannot stand for the amount. The song's loudest moment
alone, measured against the input, made a model reach for its most drive when
its own equalization raised the peak; the most saturated moment alone left
the loud peaks of a tape at a tenth of the knob, a few tenths of a dB at
3 dB, since one bright transient reached it first.

The `TransformerModel` circuit is not offered: it saturates on flux and
differentiates back to voltage, as a real core does, so its crest rises with
the drive (by 4.1 dB against its linear response at +24 dB on By Now) and it
cannot take peak off a song. The Saturation effect's transformer lowers the
peaks steadily with the drive, by up to 10 dB on the same master.

## The tape alignments

| Preset | Speed | EQ | Tape | Track | Bias | Losses | Head bump | Head | Electronics | Even harm. | Output iron | Operating level | Low end |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 30 ips Clean master | 30 ips | AES/CCIR | High output | Half | 0.50 | 0 | 0 | Bump | Ideal | 0 | 0 | 0 dB | Whole |
| 15 ips Master | 15 ips | CCIR | Classic | Half | 0.50 | 0.50 | 0.50 | Contour | Circuit | 0 | 0 | 0 dB | Machine's |
| 15 ips Colored | 15 ips | NAB | Classic | Half | 0.45 | 0.60 | 0.80 | Contour | Circuit | 0.25 | 0.30 | +3 dB | Machine's |
| 7.5 ips Warm | 7.5 ips | NAB | Classic | Half | 0.50 | 0.75 | 0.80 | Contour | Circuit | 0.20 | 0.40 | 0 dB | Machine's |
| 3.75 ips Vintage | 3.75 ips | NAB | Vintage | Quarter | 0.45 | 1.00 | 1.00 | Contour | Circuit | 0.40 | 0.50 | +3 dB | Machine's |
| 30 ips Fat | 30 ips | NAB | Classic | Full | 0.50 | 0.40 | 1.00 | Contour | Circuit | 0.15 | 0.30 | 0 dB | Whole |

None moves the pitch or adds noise: wow and flutter, hiss, hum, the bleed
between channels and the channels' alignment tolerance stay off, as a
mastering transfer keeps them. 15 ips Master is the default.

The machine's playback amplifier is AC coupled through a second-order
Butterworth high-pass at 24 Hz: with it, every alignment loses about 5 dB at
20 Hz and 1 to 2 dB at 31.5 Hz. At 15 ips and below the head bump sits low
enough (40 to 90 Hz) to keep the bass full above it, and that roll-off is part
of their sound. At 30 ips the bump rises to 144 to 180 Hz and the low end
under it thins out, so both 30 ips alignments keep the low end whole: a
pole-zero swap after the machine cancels the poles of that high-pass and puts
those of a 5 Hz one in their place. 30 ips Clean master, with no head bump
and no losses beyond the reproduce gap's, is then flat within 0.4 dB from 20
Hz to 16 kHz (the gap's cutoff leaves 20 kHz 4.8 dB down at 48 kHz); 30 ips
Fat keeps its 2.5 dB bump at 125 Hz over a low end within 1.6 dB down to 20
Hz. Their record emphasis stays the standard one: raised, it saturates the
bright transients further for the same loud peaks, and on By Now at 3 dB it
added 2 to 3 dB more distortion across the band.

## How a model reaches the amount

1. **Alignment.** The song's integrated loudness is brought to the model's
   0 VU (the level its own calibration uses: -12 LUFS for the tape and the
   preamp, -16 LUFS for the Saturation effect's models), so the same song
   saturates alike whatever level it arrives at. The output is taken back by
   the same gain.
2. **The linear response.** The whole song is rendered once through the model
   at its least drive, 40 dB below its alignment, and brought to the song's
   loudness. It depends on the song and the model alone, so it is kept while
   neither changes (the song is recognised by a hash of every sample).
3. **The sample.** The 24 loudest moments of the song, the 8 loudest of the
   linear response, 32 loud peaks spread evenly over the song, and 8
   second-long windows spread over the song's loudness are rendered, each
   after 0.4 s of what precedes it, at a drive. The amount they predict is
   what nine in ten of the loud peaks they cover lose against the linear
   response once the loudness the windows measure is kept, both corrected by
   what the nearest whole render measured beyond the sample.
4. **The drive.** It is solved on the sample by regula falsi (Illinois) over
   the model's drive range, to 0.005 dB. The range reaches 24 dB below the
   circuit's own least drive, the level into the circuit lowered by the
   difference and raised back after it, because the least drive of some tape
   alignments already saturates bright transients by more than 1 dB.
5. **The whole render.** The song is rendered through the model in stretches
   of 10 s, in parallel, each started from rest 1.5 s earlier. Every join is
   checked against the stretch before it to 1e-6 of the peak; a join that
   failed would be rendered again with four times the run-in, then the whole
   song in one pass. The stretches follow the song's length alone, so the
   result is the same, to the bit, on any machine.
6. **The gain.** The output gain makes the loud peaks lose exactly the
   amount. The loudness then equals the input's to within 0.05 dB; if not, the
   drive is solved again with what the render measured, within a bracket of
   the drives already rendered.
7. **The bounds.** When even the least drive saturates further than asked, the
   least drive is used and the output raised to the amount. When the most
   drive cannot reach it, the most is used and DSPark's sine knee, after the
   model, takes the rest with the loudness kept.

Nothing from an earlier render enters a whole render but the linear response
of the same song and model, so the published and exported audio depends on the
song and the settings alone. A provisional preview of a changed knob uses the
sample alone, with what the last whole render measured, while the whole song
is rendered. At an oversampled rate, and in the preview, the model streams with
the solved drive, gain and knee, its delay reported to the chain.

## Measured on four finished masters

`tools/diagnostics/SaturationTrackAudit.java` on the packaged 1.4.1 image
(`quickmaster.jar` `9d42eb0c...`, DSPark Java 0.2.8 `fc89da3d...`), By Now,
Quiet Gold, Billie Jean (80s Glam Metal) and Wicked Game (80s Synthwave), 48
kHz stereo, 3.4 to 5.1 minutes, every analog model and tape alignment at 1, 3
and 6 dB: 108 cases, all passing. In every case the meter never showed a gain
and the most that nine in ten of the loud peaks read was the knob's to
0.0001 dB; every second render was identical to the bit and every source file
unchanged. Times on a 16-core desktop, from a fresh stage, so they include the
linear response, which the application keeps between edits of the same song
and model.

| Entry | Time per edit (s) | Whole renders | Error of the loud peaks' reading (dB) | Worst loudness change (dB) | Loud peaks' median at 3 dB (dB) | Deepest at 3 dB (dB) | Sine knee |
|---|---|---|---|---|---|---|---|
| Tube preamp | 6.0 to 13.3 | 1 to 3 | 0.0000 | 0.039 | 1.5 to 2.4 | 4.9 to 6.4 | 0 of 12 |
| Transformer | 1.5 to 3.1 | 2 to 3 | 0.0000 | 0.047 | 2.0 to 2.4 | 4.0 to 5.7 | 0 of 12 |
| Multi-stage | 10.8 to 17.4 | 2 to 3 | 0.0000 | 0.038 | 2.3 to 2.7 | 3.6 to 4.4 | 0 of 12 |
| Tape 30 ips Clean master | 10.2 to 16.9 | 2 to 3 | 0.0000 | 0.032 | 2.1 to 2.6 | 4.3 to 5.8 | 0 of 12 |
| Tape 15 ips Master | 7.1 to 24.4 | 1 to 4 | 0.0001 | 0.049 | 1.6 to 2.2 | 5.0 to 8.2 | 2 of 12 |
| Tape 15 ips Colored | 6.4 to 19.1 | 1 to 3 | 0.0000 | 0.048 | 1.3 to 2.2 | 4.6 to 8.3 | 2 of 12 |
| Tape 7.5 ips Warm | 5.9 to 18.3 | 1 to 3 | 0.0001 | 0.045 | 1.6 to 2.1 | 4.9 to 7.9 | 3 of 12 |
| Tape 3.75 ips Vintage | 6.5 to 46.7 | 1 to 5 | 0.0001 | 0.044 | 1.5 to 2.1 | 5.9 to 6.3 | 2 of 12 |
| Tape 30 ips Fat | 7.4 to 17.7 | 1 to 3 | 0.0001 | 0.051 | 2.2 to 2.4 | 4.5 to 6.5 | 1 of 12 |

At 3 dB the loud peaks' median lies between 1.3 and 2.7 dB, where the sine
knee's lies at 2.3 dB on By Now, and a few bright transients lose up to 8 dB
through the tape. At 6 dB a tape at its most drive takes about 4 to 5.5 dB off
the loud peaks: in 10 of the 24 tape cases at 6 dB the sine knee after it took
the rest, with the loudness kept. The slowest case, 3.75 ips Vintage at 6 dB on
Billie Jean, solved near the tape's most drive in five whole renders.

The song's own peak follows from the model's colour and from where the
saturation acts. Against the input, the slower tape alignments' equalization
raises a limited master's peak: at 1 dB their output peak lies 0.4 to 2.7 dB
above the input's. The 30 ips alignments lie within 0.8 dB of it at 1 dB.
That is the colour of the alignment, and the Hard-Clip card and the limiter
after it take care of it.

`tools/diagnostics/ClipsUiAudit.java` on the same image, Quiet Gold: the menu
holds Soft clip (Sine, Tanh, Golden knee), Tube preamp, Transformer,
Multi-stage and Tape machine (its six alignments), names a legacy preset's
curve, and the published PCM equals a cold render to the bit for the sine and
golden curves and for 15 ips Colored at 3 dB, with the meters on the audible
plan and the A/B caches kept.

## Tests

- `AnalogSaturationTest`: on circuits with memory, filters and delay, the
  linear response equals an independent one-pass render hop by hop, an
  all-pass ahead of the curve raises a limited song's peak and the circuit is
  still driven only as far as it saturates, the loud peaks lose exactly the
  amount with the loudness kept, the stretches join into one
  continuous pass, a level that rises with the drive is corrected by the
  renders, zero and silence leave the input alone, the same song saturates
  alike at any level, and a least drive that saturates too much still gives
  the exact amount.
- `SaturationProcessorTest`: in the real pipeline, the curves render as before
  to the bit; every model and every tape alignment takes exactly the amount
  off the loud peaks of an independent linear response, with the loudness kept
  and the meter reading the knob on them; on a limited song the Transformer
  and the tape alignments that raise its peak most reach 1 dB without the knee
  and far below their most drive; the streamed model plays what the whole
  render made; zero is a bypass for every type; older presets keep their curve.
- `tools/diagnostics/SaturationTrackAudit.java`: the same on whole real songs
  through the packaged classes, with time, renders, drive, knee, the meter, the
  song's peak against the linear response and the input, determinism and the
  source unchanged.
- `tools/diagnostics/ClipsUiAudit.java`: the real controls, the menu and its
  submenus, and the published PCM equal to a cold render.
