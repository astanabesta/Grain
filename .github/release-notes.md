## Grain Photo vVERSION — video mode (Android)

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.6 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.51 — 4:3 and 1:1 clips at full sensor size (Android)

- **A `4:3` clip was 2160 × 2880, not the sensor's whole picture.** With `VIDEO QUALITY` on `4K`
  the `4:3` frame now takes the camera's largest 4:3 stream (up to 16 MP): a 4080 × 3060 sensor
  gives a 3060 × 4080 clip (4080 × 3060 with the phone turned), and `1:1` gives 3060 × 3060.
  `BODY` (9:16) stays 2160 × 3840.
- **If the phone's encoder will not take the full frame**, the clip is recorded at the UHD size for
  the same shape (2160 × 2880 for `4:3`) or at 1080p, and a message says so. The other codec is
  tried first — HEVC when H.264 refuses the frame — and the receipt records the frame that was
  asked for, the frame that was recorded and the camera stream the clip was drawn from.
- **The receipt now also shows the clip's actual frame rate**, which can be lower than 30 fps at
  the largest sizes.

### What's new in v0.9.50 — real 4K video (Android)

- **Clips were not really 4K.** With `VIDEO QUALITY` on `4K` the camera asked for a 4K stream
  together with the still-capture streams, a combination most phones refuse. The camera then fell
  back to a 1080p stream for the rest of the session, and the clip was 1080p (with a
  `4K STREAM UNAVAILABLE` message when the phone refused the combination). A 4K video session is
  now the 4K stream on its own, so it opens.
- **The quality tag is honest.** `4K` shows in the viewfinder and on the clip only while the camera
  really runs a 4K stream and the clip really is 4K. If the phone or its encoder cannot do 4K, the
  clip is 1080p, a message says so, and the receipt records the stream the clip was drawn from
  (`source`).
- **4K encoders are given the level 4K needs** (H.264 and HEVC level 5.1), which some phones
  require before they accept a 4K frame.

### What's new in v0.9.49 — clips fill the frame, the right way up (Android)

- **A clip recorded with the phone turned sideways came out as a small, sideways picture with a
  black frame around it.** The picture was drawn into the clip at the viewfinder's own pixel size
  instead of the encoder's, and it was not turned to match the screen. A clip now fills its frame
  edge to edge and is upright whichever way the phone is held.
- **The viewfinder no longer zooms in when the phone is turned sideways.** It showed the middle of
  the scene at 1.8× because the picture was scaled to the turned screen's shape. It now shows the
  same picture as upright: the whole scene in `BODY`, the same crop for `4:3` and `1:1`.

### Previously in v0.9.48 — video recording fixed (Android)

- **Pressing record in v0.9.47 showed an error and saved no clip.** The clip's encoder was asked for
  its input surface after it had already been started, and Android only allows that while the
  encoder is configured ("valid only at Configured state; currently at Running state"). The surface
  is now created at the right moment, so recording starts. If you installed v0.9.47, update to
  this version to record.

### Previously in v0.9.47 — video mode (Android)

- **`DRIVE` has a new stop: `VIDEO`.** Turn the drive dial to `VIDEO` and the shutter starts and
  stops a clip. What you see is what is recorded: the viewfinder draws every frame into the
  encoder with the same film look, the same crop and the same zoom, so a clip looks like the photo
  you would have taken.
- **Sound is on by default.** The first clip asks for the microphone. If you decline, clips still
  record — silently — and are tagged `MUTED`.
- **Sizes:** `1080p` (default) or `4K`, 30 fps; frame shapes `BODY` (9:16), `4:3` and `1:1`; `H.264`
  (default) or `HEVC`. If the phone has no HEVC encoder the clip is H.264, and if it refuses 4K the
  clip is 1080p — the receipt says which.
- **A `VIDEO` tab appears in `MENU`** (only while `DRIVE` is `VIDEO`) with thirteen rows: video
  quality, frame shape, bitrate, codec, stabilization, flicker reduction, microphone, microphone
  tuning, noise reduction, auto gain, audio quality, clip limit and rec lamp.
- **Clips stop and save themselves at the clip limit** — `5:00` by default (`3:00` and `1:00` are
  the other choices).
- **While recording:** a red frame around the picture, a blinking red lamp (the `REC LAMP` row turns
  it off) and a `REC` pill with the elapsed time and the limit — it counts down in the last 30
  seconds. The film dial, `DRIVE`, quality, camera, aspect ratio, rotation, `Q`, the image-quality
  menu and the blackout viewfinder lock, so a clip keeps the look it started with; shutter, ISO,
  EV, focus and zoom stay live.
- **Clips live in the roll** with a play badge and their length, play back with a scrub bar (in
  `PLAY` and on the gallery page), keep a capture receipt (`DISP`), and can be saved to
  `Movies/Grain` or shared.
- **iOS is unchanged this round** (stills only).

### Previously in v0.9.46 — a tour the first time you open the app

- **The first-run tour grew three steps.** After the intro you now meet the camera before you use
  it: tap the numbered markers on the camera back to learn each control, turn a **working film
  dial** to feel how switching films works (with a peek at FILMS & TUNING), and walk through
  PLAY → grid → gallery swipe in three quick panels.
- **First-visit hints, once each:** a toast right after the tour (film dial + menu), a tip the
  first time FILMS & TUNING opens, a hint the first time you press PLAY, and a swipe reminder the
  first time you open the photo grid.
- **Replay anytime:** `MENU → SET UP → INTRO GUIDE` now starts at "Meet your camera".

### Previously in v0.9.45 — swipe inside the gallery too

- **The gallery photo page swipes now.** MENU → gallery → tap a photo: drag that photo left or
  right to step to the previous/next one — the same drag-follow feel as the viewer (momentum,
  edge rubber-band, tap the side zones), and neighbours are pre-decoded so the swap never flashes
  black.
- The photo's details below the image (name, save/share, receipt, delete) follow the swipe — each
  step rebinds the page to the new photo.
- Vertical drags still scroll the page as before; the PLAY viewer keeps its v0.9.44 smooth swipe.

### Previously in v0.9.44 — smooth gallery swipe

- **The photo viewer finally swipes like a gallery should.** The old viewer held a single image:
  a fling cleared the screen to **black**, decoded the next photo, then popped it in — your finger
  never moved anything. It is now a drag-follow pager: the photo sticks to your finger, the
  neighbour slides in from the edge, and a flick throws it with momentum.
- **No more black frames.** Neighbours are pre-decoded while you settle, and stepping to the next
  photo rotates the already-decoded pages instead of re-decoding, so the incoming photo is on
  screen the moment the swipe starts.
- **Edge rubber-band** on the first/last photo, **tap the side zones** to step prev/next, and a
  **filmstrip** under the photo — tap a thumbnail to jump; it follows your swipes.
- Unchanged: pinch zoom, double-tap zoom, DISP receipt, DRIVE delete, lever browse.

### Previously in v0.9.43 — Noir gets its own look: maximum-contrast Acros

- **Noir is retuned so it no longer reads as a Tri-X twin.** The first Noir shipped with a tone
  curve one step away from Kodak Tri-X 400 — and slightly *flatter* in the shadows — so on neutral
  scenes both black-and-white recipes developed to nearly the same photo. Noir now runs the
  Fujifilm menu's maximum-contrast grade: **Highlight −2, Shadow +4, Clarity +5** (Tri-X is
  0 / +3 / +4), on top of its +R filter and DR400 headroom — brighter whites, deeper blacks, and
  clearly its own look on any scene. All values stay real Fujifilm menu settings; the published
  Tri-X recipe is untouched.

### Previously in v0.9.42 — Noir + Aura recipes, and the black preview on return is fixed

- **Noir** — Grain's original high-contrast black and white: Acros with the +R filter, DR400
  headroom, crushed blacks, bright highlights and heavy large grain. Developed from RAW with
  Fujifilm's official Acros LUT.
- **Aura** — Grain's original soft dreamy glow: Classic Chrome at low contrast with pastel colour,
  gentle detail, and halation + bloom spreading highlight light like a diffusion filter. Developed
  from RAW with Fujifilm's official Classic Chrome LUT.
- **Black preview when returning from recents is fixed.** Going to the background destroyed the GL
  surface, but on return the camera reopened on the stale, released SurfaceTexture and then refused
  to reopen (it thought it was already open) — black screen until the tab was closed. The GL surface
  is now marked dead when destroyed, the camera only opens on the fresh surface, and a delayed
  fallback covers the case where the surface survived pause.

### Previously in v0.9.41 — MERGE: stitch or super-res, developed once

Two new stops on the DRIVE dial, both following the same rule: **capture 4 undeveloped linear RAW
frames first, then process once at the end**. No film simulation, tone curve or grain is applied per
frame — the recipe runs a single time on the merged frame, so blending happens in linear light and
grain is laid down once.

- **MERGE DETAIL** — handheld. The camera's `captureBurst` fires four RAW frames at sensor cadence
  and the existing sub-pixel super-resolution accumulator folds them into one higher-detail frame.
  No tripod, no OIS vibration, and no merge work between shutters. Hand jitter supplies the
  sub-pixel phases; the motion gate degrades locally to the reference frame instead of ghosting a
  moving subject. Total capture time is now bounded mostly by exposure time, not by four 36 MP
  merges.
- **MERGE PANO** — guided 4-shot sweep. Hold level and pan slowly in one direction; frames are
  registered by a coarse-to-fine translation search, snapped to even raw pixels so the Bayer phase
  stays intact, then folded into one wider canvas with feathered seams and a ghost gate. The canvas
  keeps the full horizontal union and the vertical strip every frame covers, so there are no holes
  and no boundary warp. **v1 is translation-only**: pan straight rather than rotating the phone.
- **Memory-safe at 36/48 MP.** DETAIL folds each burst frame into the super-resolution accumulator
  as it is read. PANO spools each undeveloped linear RAW to a private cache file and reads back only
  the row strips the stitch needs — four full-resolution sensor frames are never stacked on the Java
  heap. The spool carries the HAL calibration metadata and is deleted on success, failure or cancel.
- Tripod **HI-RES 36/48/112 is unchanged**; it still uses its settle timer and OIS sub-pixel shifts.
  Use MERGE DETAIL when the subject might move.
- Output for both MERGE modes is **one finished JPEG**; no per-frame or reference DNG is written and
  no new re-editable file format is introduced.

New `MergeMerger` and `MergeFrameStore` are pure Java and covered by JVM tests: known-pan recovery,
full canvas coverage, seam-free overlap, moving-subject rejection, dropping unregisterable frames,
4-frame super-resolution, spool metadata/pixel round-trip, and byte-identical PANO output from file
sources. A `DriveModes` test pins the new stops and their zero-length settle timer.

Not in this release: **merging existing DNGs from the gallery** (needs a DNG/TIFF reader plus
calibration metadata — a separate subsystem), homography/rotation correction for PANO, and boundary
warp. If a HAL delivers fewer than four frames in the rapid burst, DETAIL merges the frames that
did arrive (or falls back to a single-frame capture if only one arrives).

### Previously in v0.9.40 — the viewfinder is the right way up again

Portrait preview came out upside down with left/right motion reversed, and didn't match the saved
photo. Cause: the GPU quad bound texture coordinate (0,0) to the **top-left** corner, but Android's
SurfaceTexture/TextureView uses GL convention where (0,0) is **bottom-left** (HWUI draws the layer
with UV quad Rect(0,1,1,0)). That flipped the sampled image — a 90°-rotated rear stream turned
sideways, and a mirrored front stream turned a full 180°. The GL quad now uses the exact framework
mapping, so the GPU viewfinder samples the same texels as the classic TextureView path: right way
up, correct motion, and the same framing as the photo. A new test compares GL sampling against the
TextureView transform at every display rotation and zoom, so this cannot regress.

### Previously in v0.9.39 — fixes the Xiaomi startup crash

A crash report from a Xiaomi (Android 16) showed the exact cause: `S0032: no default precision
defined for variable 'uLut'`. GLSL ES 3.0 gives `sampler3D` no default precision in fragment
shaders, so the live-look shader failed to compile on strict drivers — and because shader
compilation happens on GLThread, it took the app down at startup. Both samplers are now explicitly
precision-qualified. On top of that, *any* future GL-thread failure now degrades to the classic
TextureView viewfinder instead of crashing: the camera keeps shooting, only the live film look is
lost on such a GPU.

### Previously in v0.9.38 — hotfix: the freeze is gone

v0.9.37's GPU readback let the histogram, focus peaking and magnifier ask the GPU for pixels
directly — and those all run on the UI thread, so the whole app could stall and die. Preview
readback is now a small cached frame the GPU refreshes in the background while tools are asking;
callers always get an instant snapshot instead of waiting on the graphics pipeline. Same live look,
no freezes.

### Previously in v0.9.37 — the viewfinder shows the film, live

Before, RAW film recipes only revealed their true look after the shot — the preview carried the
exposure and white balance, but the film's colour science, tone curve and grain character only
arrived at develop time. Now the viewfinder **is** the output: the camera feed runs through the
GPU, and every pixel passes through the exact transform the develop pipeline will apply — tone
model, film LUT, sensor calibration, Apple's Smart HDR path, *your* per-film tuning — baked once
per recipe into a 3D look-up table. One texture fetch per pixel: the GPU barely notices (a video
player works harder), so no, it's not too much pressure — it's how every serious filter camera
works. Plain ISP looks (Daylight, Coast, Golden, Afterhours) keep showing the phone-does-it-live
feed they always showed. If a device can't do GL ES 3, Grain quietly falls back to the old
preview instead of going dark.

### Previously in v0.9.36 — the gallery that stops sulking

Photos, playback and saving shared one background worker, so a wall of gallery thumbnail decodes
could stand in line ahead of everything else: empty gallery cards, a photo that took forever to
appear, a Save that seemed to do nothing — and a PLAY button that quietly waited its turn until
the app was restarted. Now playback and the photos list run on their own priority worker,
pictures you already flipped past are never decoded at all, queued gallery thumbnails cancel
themselves the moment you leave the page, tapping PLAY during a save tells you to hold on a
second instead of ignoring you, and a batch save that partially failed says how many failed
instead of pretending all went well.

### Previously in v0.9.35 — a bigger level gauge

The Sony-style level gauge grew ~20 % — easier to read at a glance on large screens, same
proportions and behavior.

### Previously in v0.9.34 — the level gauge, drawn like the Sony reference

Re-measured the dual-axis electronic level against the Sony Alpha reference and redrew it to
match: the pitch stack is now five squares with the **middle three larger** and the active cell
filled solid, the center is bracketed by "[" "]" with **hourglass pointers and midline outline
squares**, and roll is now a **thick dark arc bar that slides between three fixed tick squares**
on each side — the dark filled section moving with tilt, exactly like the reference. Green when
true, thin outlines, transparent background, accel+gyro-fused gravity sensor as before.

### Previously in v0.9.33 — golden guides, eye where you want it

Three gifts for composition: the **golden spiral is fixed** — a paint-style slip made its arcs
render as giant filled wedges that greyed out the preview; it now draws as a true
stroke-only Fibonacci spiral of golden rectangles with connected quarter-circle arcs. **Golden
grid** joins FRAMING GRID as its own guide (phi divisions on both axes) — one guide at a time,
never two together. And the new **SPIRAL EYE** row lets you park the spiral's focal point in any
of the four corners. The Sony-style dual-axis level gauge stays: fused gravity-sensor readings,
five-square pitch stack, mirrored roll arcs with the active section filled, green when true.

### Previously in v0.9.32 — the zero-copy remote viewfinder

REMOTE VIEW rebuilt on the architecture Monect and scrcpy use: the screen is captured by
MediaProjection and fed **straight into the hardware encoder's GPU surface** — no GL readback,
no CPU frame conversion, no fighting the camera preview. The result: 30 fps instead of 20,
a realtime-priority encoder allowed to hold at most one frame, and a fresh keyframe the instant
a viewer joins. What you see on the phone is exactly what the PC window shows — grids, level
gauge, REC tag, capture moments and all.

Heads-up: Android asks for screen-capture permission the first time you enable it per app start
(the same consent Monect shows), and while streaming there is a minimal "Grain remote view"
notification — a system requirement for every screen sharer, not us being chatty. Pairing rule
is unchanged: viewer 0.2+ finds the phone by itself, you type the 5 letters.

### Previously in v0.9.31 — fix the striped stream

The remote feed came out as green/purple vertical stripes on some encoders: `COLOR_FormatYUV420Flexible`
byte-buffer input is ambiguous and this phone's encoder read our planar I420 as semi-planar NV12,
smearing chroma per column. The stream now fills the encoder through `getInputImage()` with the
device's true plane strides (byte path kept only as fallback), and the SPS/PPS normalizer learned
to unpack avcc-style length-prefixed headers properly. Feed decodes clean.

### Previously in v0.9.30 — find the phone like Monect does

1. **Auto-discovery**: the phone now answers the viewer's `GRV1 FIND` broadcast with its Wi-Fi address — the new `grain-remote` v0.2 just asks for the 5-letter token, no IP typing. (Grab the new viewer build where you got the old one.)
2. **The right IP, always**: the REMOTE VIEW row previously showed the phone's *first* IPv4 — with mobile data on that could be the cellular or a 100.64.x.x carrier address a PC can never reach. It now prefers the Wi-Fi interface and skips cellular/CGNAT ranges entirely.
3. Works the same whether the PC is on Wi-Fi or **plugged into the router with a cable** — same LAN either way; only a router with "AP isolation"/guest network enabled can still block it.

### Previously in v0.9.29 — remote stream robustness

Every keyframe now carries its SPS/PPS headers (Annex-B, normalized even if this phone's encoder
only handshakes them once or in avcc form). Without this the Windows viewer could stay black on
encoders that never repeat headers in-band — now the picture locks on within the first second,
every time. No other changes; the remote viewfinder feature itself landed in v0.9.28, below.

### Previously in v0.9.28 — watch your frame on the PC monitor

1. **REMOTE VIEW** (MENU → SET UP): the phone streams the masked viewfinder frame — exactly what the sensor sees inside the film border — as H.264 over Wi-Fi (UDP 720p20, ~4 Mbps) to the companion **Grain Windows viewer**, plus a 10 Hz metadata sideband (ISO / shutter / aperture / EV, recipe name, framing-grid style, AF mode + focus point, roll & pitch, rotation, busy state). Tap the menu row once to enable; it shows the phone's Wi-Fi address and a 5-character token to type into the viewer.
2. Keeps an eye on itself: while a viewer is connected the phone OSD shows a small **REC** tag inside the frame, the stream pauses cleanly during shots/bursts (no torn frames), and everything stops the moment you leave the app or flip the toggle off.

The Windows app itself ships separately — this APK is the sender half.

### Previously in v0.9.27 — crisp golden spiral + true Sony level gauge

1. **Golden spiral, now bold**: the tiling and arc geometry are byte-verified against a real golden-spiral figure (cuts at 61.8%, eye winds to bottom-right), and every framing grid now draws **72% white with a dark drop shadow** instead of the old faint hairlines — readable on bright scenes.
2. **The leveler is the Sony gauge now**: center stack of 5 squares tracks **pitch** (the active square fills; center square green when the camera axis is horizontal), the two side **arcs rotate with roll** carrying tick squares, with static bow-tie pointers at 3 and 9 o'clock as the zero reference. Level both axes → green lock.

### Previously in v0.9.26 — first spiral + compact level
Spiral/leveler v1: replaced by this redrawn pair on your feedback.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.26

1. **Golden ratio = the golden spiral.** Replaces the plain phi-grid behind the same cycle slot: golden rectangles tile inward with a quarter-circle arc per square, winding into the eye at the frame's bottom-right — the overlay composition guides actually use. Works in portrait and landscape.
2. **The leveler now looks like Sony's**: two short white dashes straddling center rotate with roll; a compact chevron above/below center tracks pitch; both axes true → green with a center dot. No more long horizon lines crossing the frame.

### Previously in v0.9.25 — dual-axis level
Electronic level gained pitch (gravity sensor) alongside roll.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.25 — the leveler knows pitch now

The electronic level (SET UP → ELECTRONIC LEVEL) gains the Sony-style second axis: a **pitch chevron** riding the frame's vertical center, fed by the gravity sensor. It sits on the side the camera is tilting toward and slides toward center as you level out; roll and pitch both true → everything snaps **green** with a center dot, just like the camera in that reel.

### Previously in v0.9.24 — golden-ratio grid
FRAMING GRID cycle: Off → Thirds → Square → Diag + Square → **Golden ratio** (φ cuts at 38.2%/61.8% + center dot). If the fifth style doesn't show for you, make sure the update actually installed (this release's APP UPDATE carries it).

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.24 — phi grid

**FRAMING GRID** gains a fifth style: **Golden ratio** — the φ cuts (38.2% / 61.8%) on both axes with a center dot. The cycle is now Off → Thirds → Square → Diag + Square → Golden ratio.

### Previously in v0.9.23 — Sony-style framing grids
Grid styles: Off / Thirds / Square (square cells) / Diag + Square (corner-to-center diagonals).

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.23 — four grid styles

**SET UP → FRAMING GRID** now cycles: **Off → Thirds → Square → Diag + Square**, matching Sony's grid-line choices (Square uses true square cells across your aspect, Diag + Square adds the corner-to-center diagonals that make tilted frames instantly readable). The little Composition-grid toggle in preferences stays as the on/off shortcut and remembers your chosen style; anyone who had the grid on lands on Thirds automatically.

### Previously in v0.9.22 — Development picker for iPhone recipes
Every iPhone look gains the Fuji films' **Development (Grain)** switch (Clean / First version) in the gallery editor's new GRAIN section: Apple tone and colour as published, smoothing stages optional — First version renders grittier texture in hair, beard and fabric.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.22 — Development picker for iPhone recipes

By request: the Fuji films' **Development (Grain)** choice now exists on every iPhone look too, inside the gallery editor under a new **GRAIN** section (right after DETAIL):

- **Clean** (default — unchanged): the faithful iPhone Smart HDR development, including its smoothing stages.
- **First version**: Grain v0.2.0's render path — smoothing stages off, hair/beard/fabric texture comes through grittier, the same way Reggie's Portra and the other films render. The look's white balance, tone and colour stay exactly as published; only the development stages differ.

Nothing else moved: the full iPhone tuner (LIGHT / COLOR / DETAIL sliders + tone curve) is untouched, the TUNED badge works as before, long-press on the row resets to Clean, and the choice is saved per recipe and reported in the receipt as `Development (Grain): First version`.

### Previously in v0.9.21 — frame stack now actually earns its noise win
Measured-noise motion gate (fixes 43% phantom gating on lying HAL profiles) + tolerance in pair-difference sigma. Still-scene stacking gain now actually reaches the photo.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.21 — measured-noise motion gate

User evidence (thank you!): a successful 3-frame stack showed `stackGatedPct: 42.9` on a **still** scene and measured at noise parity with the single-frame shot. Root cause: the merge's motion gate was calibrated from the camera HAL's self-reported noise profile — and on MediaTek hardware that profile under-reports by ~6× (shot) to ~190× (read), so the "2.4-sigma motion tolerance" was really a 1-sigma hair-trigger: almost half of every frame's pixels were rejected as phantom "motion", and the stack merged a fraction of what it should.

The gate now runs on the same trusted noise model the develop pipeline uses: HAL profile × calibration, clamped against a measurement taken on the reference frame itself at merge time. On a still scene, gating collapses from ~43% to a few %, and the √3 (≈1.7×) noise reduction actually reaches the photo — most visible in walls, skies, skin, and shadow. A regression test replicating this phone's lying profile pins the fix.

### Previously in v0.9.20 — stack automatic can no longer stall
Receipt rekeyed to the held burst result (tryFinish timestamp-equality deadlock), terminal desync failures with counted toasts, post-assemble backstop: worst case fails clearly inside ~6 s.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.20 — the timeout toast is gone for good

**"Photo capture timed out" with FRAME STACK = AUTOMATIC.** Found the last escape hatch, and it was a subtle one: when the camera pipeline drops the burst frame's *result* (metadata) which also carries the JPEG, v0.9.19's fallback correctly found an adjacent frame's result — but a timestamp-equality check further down the receipt path then rejected it with a *silent* return, and with the safety-net already disarmed, the shot sat until the 12 s watchdog. Three fixes close every variant of this:

1. The receipt is now keyed to the result the burst actually holds — a dropped JPEG result degrades to same-burst sibling metadata instead of deadlocking.
2. Every desync state inside burst assembly now fails the shot **immediately and loudly** (toast lists frames/JPEG/result counts) instead of waiting on anyone.
3. The success path gained a terminal guarantee: if assembly leaves the shot incompletable for any reason, it fails at once — the 6 s salvage and this backstop mean the 12 s watchdog should now be unreachable in practice.

Worst case on problematic hardware is now a clear error inside ~6 s (or a degraded single/partial-frame photo), never a frozen shot.

### Previously in v0.9.19 — critical hotfix: RAW captures develop again
Fixed the v0.9.17/18 RAW-develop NPE (stack label read after the frame release) with a new end-to-end smoke test, plus the first round of burst-desync hardening.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.19 — two v0.9.17/18 regressions fixed

1. **"RAW development failed: …stackCount… null object reference" on every RAW shot.** The v0.9.17 EXIF label for stacked photos read the frame **after** the develop pipeline deliberately frees the 225 MB pixel buffer (`frame = null`) — so every RAW capture, stacked or not, died at the EXIF stage. The stack count is now captured before the release. A new end-to-end smoke test drives a synthetic RAW through the full develop + EXIF + JPEG path so this class of regression can never ship again.
2. **Stack-automatic shots time out at 12 s.** If the camera pipeline dropped a burst frame's *metadata result* (observed on MediaTek HALs), the receipt was keyed to a non-JPEG frame's timestamp, the finalizer's timestamp invariant failed silently, and the salvage routine then skipped itself. Now: the receipt result is keyed to the JPEG's own timestamp, missing metadata fails the shot loudly and immediately, and the salvage always resolves — merge partial, single-frame fallback, or a clear error — inside 6 s.

Apologies for the double stumble on the stacking rollout. Everything you verified in v0.9.16 (lift-aware NR, editor tuner, Q tiles) is untouched; the stack engine itself (alignment, motion gate, noise-model coupling) is unchanged.

### Previously in v0.9.18 — frame stack stabilised
Same watchdog/decisive-salvage hardening, 3 frames everywhere.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.18

#### Fixes a possible stuck shutter on stacked captures
v0.9.17's burst could stall on "capturing RAW + phone JPEG" if the camera pipeline dropped or delayed a burst frame: the burst path registered no overall timeout and the salvage routine could leave the shot waiting on a JPEG that never came. Now:

- **Every capture path sits under the same 12 s watchdog** — single or stacked.
- **The 6 s salvage is decisive**: no JPEG → fail with a clear message; fewer frames than requested → merge the ones that arrived (a 2-frame stack is still a stack), or fall back to the plain single-frame path. A stack burst can never hang anymore.
- Stacks are **3 frames everywhere** (zoom crop and low light alike) — the difference versus 4 frames is ~1.15× noise, halve-a-heartbeat faster and kinder to conservative camera HALs.

If a stack still fails on your device, the toast now says exactly which stage starved ("n/3 raw frames in"), and **SHOOT → FRAME STACK → OFF** stays the escape hatch.

### Previously in v0.9.17 — multi-frame RAW stacking (automatic)
RAW recipes auto-burst 3 frames into one for zoom crops and low light: Bayer-phase-safe global alignment, per-pixel 2.4-sigma motion gate (moved subjects fall back to frame 1 — can never ghost), frame-measured noise model follows the stack so NR relaxes by the real gain. Receipt reports stackFrames/stackGatedPct/stackMeanShiftPx.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.17

#### Computational photography arrives: stacks like the big vendors
RAW recipes now automatically capture a **burst of 3–4 back-to-back frames** and merge them into one, exactly the way the phone's own app closes its detail gap. Automatic, and only where it matters:

- **2× / zoomed shots** → 3 frames (a digital crop uses a quarter of the sensor's photons; the stack wins ~2× of them back).
- **Low light** (roughly ISO 400+ territory, metering-based) → 3 frames, 4 when darker.
- Bright daylight and non-RAW recipes stay plain single captures — nothing about them changes.
- **SHOOT → FRAME STACK** can turn it off (AUTOMATIC/OFF).

#### Motion-safe by construction
Frames are aligned globally (fast thumbnail search, Bayer-phase-safe shifts), then merged with a **per-pixel motion gate**: any pixel where a frame disagrees with the reference by more than ~2.4 sigma of the sensor's noise model is dropped from the average *there*. Your subject can move — the moving area simply falls back to frame 1, so the output can never ghost or double; worst case is exactly the photo you'd have taken before. Hand jitter is the *good* part: it's what alignment eats for free.

#### The numbers you can check
- The merged frame is developed by the exact same pipeline — but the noise it measures is now genuinely ~2× lower, so denoise automatically relaxes and texture survives.
- The photo receipt reports `stackFrames`, `stackGatedPct` (how much of the frame the motion gate rescued) and `stackMeanShiftPx` (how much your hands trembled).
- The saved DNG, when RAW saving is on, holds reference frame 1 (a real single capture), and the EXIF description says "N-frame stack".

Unit-tested on synthetic raw bursts: 4-frame noise variance quarters, alignment eats ±8 px shifts without tearing the Bayer pattern, and a moved subject is recovered from the reference frame bit-for-bit.

### Previously in v0.9.16 — lift-aware NR follows √gain
Shadow denoise for iPhone looks tuned down to keep shadow texture (caps 2.5× luma / 3.5× chroma on the tonal-gain response).

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.16

#### Lift-aware NR follows √gain instead of raw gain
v0.9.15's first pass was visibly cleaning shadows but smoothing too hard in the deepest zones. The extra denoise now scales with the **square root of the tonal gain** (the visible noise sigma, not the variance) and the caps drop: luma up to **2.5×** (was 3.5×), chroma up to **3.5×** (was 5×). On XS Max Warm that means the bottom octave gets ~1.6× luma / ~2.4× chroma cleanup instead of 2.7×/4× — shadow blotches are still fought, but skin texture, fabric weave and hair strands in shaded areas keep their honest detail back.

The tuner-coupling behaviour is unchanged: deepen with Shadows − and the cleanup digs in, lift Shadows + and it relaxes. Mid-tones/highlights remain pinned at exactly the v0.9.14 behaviour.

### Previously in v0.9.15 — lift-aware noise reduction for iPhone looks
Per-code luminance-gain tables of the actual tone transfer (recipe + style grade + tuner) drive the guided-filter denoise: lifted shadow zones get proportionally more cleanup, zones the tone map compresses keep old behaviour. Receipt prints the ratio as `liftNr`.

### Previously in v0.9.14 — the Q menu joins the iPhone editor
Q on iPhone looks now shows the editor tiles (EXP · HI · SHDW · SAT · SHARP · NR · CLAR · VIBR · WARM · CNTR + GRAIN, steps of 5), same per-look store as the SETTINGS editor.

### Previously in v0.9.13 — the iPhone editor tuner
Gallery-style sliders for the five iPhone looks: Light (Exposure…Fade + tone curve), Color (Saturation, Vibrance, Warmth, Tint), Detail (Sharpness, NR, Clarity) — OKLab domain, vibrance skin-protected and truly different from saturation, all −100…+100 with 0 = published look, saved per look.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.15

#### Shadow denoise that follows the tone map (iPhone looks)
Measured on a real low-light pair (Xiaomi app vs Grain, same 1/100 s f/1.65 capture): our lifted shadows carried ~10× the vendor's noise, because the raw-stage denoiser never saw how much the iPhone tone map amplifies those zones downstream. Now it does. For every iPhone look the developer computes a 256-bin luminance-gain table of the *actual* neutral transfer (recipe tone + style grade + your tuner values, exposure included) and lets the guided-filter denoise follow it:

- **Deep-shadow zones** (the ones the look lifts hardest) get up to 3.5× luma and 5× chroma noise reduction — the red/green blotches in dark skin and bedsheets are targeted specifically.
- **Mid-tones and highlights keep today's exact behaviour** (weight pinned at 1, unit-tested), so texture there is untouched.
- **The tuner's tone sliders move the weights**: darken with Exposure − and the extra NR backs off; lift Shadows and it digs in. Zone weights are normalized to the mid-grey gain, so this adapts per look and per tuning automatically.

Fuji/Sony recipes are byte-identical to v0.9.14 (tables are only built for iPhone looks). The develop receipt now prints the shadow/mid NR ratio under `liftNr`.

### Previously in v0.9.14 — the Q menu joins the iPhone editor
Q on iPhone looks now shows the editor tiles (EXP · HI · SHDW · SAT · SHARP · NR · CLAR · VIBR · WARM · CNTR + GRAIN, steps of 5), same per-look store as the SETTINGS editor.

### Previously in v0.9.13 — the iPhone editor tuner
Gallery-style sliders for the five iPhone looks: Light (Exposure…Fade + tone curve), Color (Saturation, Vibrance, Warmth, Tint), Detail (Sharpness, NR, Clarity) — OKLab domain, vibrance skin-protected and truly different from saturation, all −100…+100 with 0 = published look, saved per look.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.14

#### The Q menu now speaks editor on iPhone looks
v0.9.13's editor tuner lived only on the recipe SETTINGS page; pressing **Q** still showed the old Fujifilm steppers. For iPhone looks the Q grid now is:

- **FILM · WB · WB R · WB B** — as before (viewfinder follows white balance).
- **EXP** (Exposure) · **HI** (Highlights) · **SHDW** (Shadows) · **SAT** (Saturation) · **SHARP** (Sharpness) · **NR** (Noise reduction) · **CLAR** (Clarity) · **GRAIN** (kept, Fujifilm-style) · **VIBR** (Vibrance) · **WARM** (Warmth) · **CNTR** (Contrast) · **FACE** — all editor tiles step by 5, run −100…+100, and glow orange off neutral.

The same per-look values as the SETTINGS editor, of course — adjust a tile in Q and the matching slider has moved when you open SETTINGS. The remaining ten sliders (Brightness, Lightness, Light/Dark range, Whites, Blacks, Fade, Tint) and the tone curve stay on the full SETTINGS page.

### Previously in v0.9.13 — the iPhone editor tuner
Gallery-style sliders for the five iPhone looks: Light (Exposure…Fade + tone curve), Color (Saturation, Vibrance, Warmth, Tint), Detail (Sharpness, NR, Clarity) — OKLab domain, vibrance skin-protected and truly different from saturation, all −100…+100 with 0 = published look, saved per look.

- **Android (`Grain-vVERSION.apk`):** Install directly via **MENU → SET UP → APP UPDATE** (on `v0.8.9+`) or download **`Grain-vVERSION.apk`** below and tap once to update in-place (keeps all LUTs, recipes, tunings, and photos). Still the lean build — ~5.4 MB, everything fully offline.
- **iOS (`Grain-iOS-vVERSION.ipa` — Free Sideload):** unchanged this round (sideload instructions as before).

### What's new in v0.9.13

#### A real photo-editor tuner for the five iPhone looks
Open any iPhone recipe's **SETTINGS** and the Fujifilm-style steppers are replaced by a true editor (White balance / Kelvin stay at top, as the viewfinder follows them). All sliders run **−100…+100** with **0 = the published look** (orange when changed; long-press a slider's name to reset it):

- **LIGHT** — Exposure · Brightness · Lightness · Contrast · Highlights · Shadows · Light range · Dark range · Whites · Blacks · Fade · **Tone curve** (drag knots, tap the graph to add one, drag below the graph to remove).
- **COLOR** — Saturation · **Vibrance** · Warmth · Tint.
- **DETAIL** — Sharpness · Noise reduction · Clarity.

#### Studied like a real editor, so there is no mistake
- **Vibrance is not saturation.** Saturation multiplies every colour equally (skin included); Vibrance's gain falls as a colour's own chroma rises — muted colours wake first — and human skin hues are protected. Both facts are locked in by unit tests.
- **Tonal edits preserve hue, colour edits preserve lightness** — everything runs in OKLab after the style's own grading.
- **Exposure is true EV** (linear light, applied before the perceptual stage), **Brightness** is mid-tone-weighted, **Lightness** is a broad airy lift that reaches shadows but protects highlights, **Contrast** pivots at mid-grey, zone sliders hit nested ranges, Whites/Blacks move the anchors, Fade lifts the black floor.
- The tone curve is rendered through a monotone cubic, so it can never solarize or band.
- Detail sliders scale the recipe's own develop-time amounts; the published look is untouched when everything is at 0 (verified bit-exact in tests).

Tuning is saved per look (Standard, XS Max Warm, Natural Rose, Rich Contrast, Amber Cozy each remember their own) and applies at develop time — the receipt and EXIF note when an editor tuning was used.
