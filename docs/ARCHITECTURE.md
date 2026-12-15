# Grain Photo: first device beta

## Product / platform

Separate Android application `dev.grain.photo`, targeting the user's Redmi Note 13 Pro Plus. Native Java + Camera2; no Flutter, React Native, WebView camera, backend, or runtime network access. The microphone permission (`RECORD_AUDIO`) is requested only for video clips, and only the first time one is started. The programmatic UI follows the cream/olive/orange Grain prototype. The original self-contained HTML is included under `design/` as a reference, not as the production camera.

The decision to use native Java keeps the new repo small, reuses the relevant architecture of the user's Java Camera2 engine, avoids importing an entire video recorder, and reduces CI setup. The existing Zircon app is not modified or required at runtime.

## Capture path

1. Probe the selected camera's public characteristics, request keys, JPEG sizes, WB/AF/tonemap/edge/noise modes.
2. Select the largest public JPEG at or below the chosen safety ceiling (16 MP balanced, 24 MP larger). No forced 4K video size, no assumption of access to 200 MP.
3. Configure one preview + JPEG ImageReader session.
4. On recipe selection, submit supported WB preset, recipe EV bias, edge/noise preferences and per-channel tone curves in a Camera2 preview request.
5. On shutter, freeze a Snapshot, submit TEMPLATE_STILL_CAPTURE with those settings, JPEG quality 97, and orientation. No video FPS lock or shutter-angle limit.
6. Pair the returned JPEG with its TotalCaptureResult using SENSOR_TIMESTAMP, not callback arrival order.
7. Write source bytes to a staging file before image manipulation. For the selected frame, normalize EXIF orientation and center-crop to the ratio/zoom. Do not apply a second color filter. Do not upscale.
8. Optionally retain the full-frame, unzoomed recipe JPEG. This is already ISP-processed and already has the recipe baked in.
9. Write a JSON receipt and commit a directory by rename. Only committed directories appear in the gallery.
10. User chooses whether to export/share via MediaStore; photos otherwise stay private.

Only one capture/save is allowed at a time. This intentionally avoids unbounded JPEG queues on an untested phone. Burst and zero-shutter-lag are not implemented.

## Video mode (Android)

`DRIVE → VIDEO` records a clip instead of a photo. There is no second rendering path: the GPU
viewfinder (`LivePreviewRenderer`) opens a second EGL output on the encoder's input surface and
draws the same scene — same 3D LUT, same destination quad, same zoom — into it, so the film look is
baked into every frame. `VideoRecorder` owns the encoders (MediaCodec H.264 or HEVC for picture,
AAC for the microphone) and one MediaMuxer; `VideoClock` stamps both tracks on the clock of the
first picture frame. `VideoSettings` holds the thirteen rows of the `VIDEO` menu tab and the frame
geometry; it is pure Java and unit-tested.

- A clip stops and saves itself at the clip limit (5:00 by default). The film dial, drive, quality,
  camera, aspect ratio, rotation, `Q` and the blackout viewfinder are locked while it records.
- Without `RECORD_AUDIO`, or with the microphone unavailable, the clip is recorded silently and
  tagged `MUTED`; nothing is lost.
- If the phone has no HEVC encoder the clip falls back to H.264, and if it refuses 4K it falls back
  to 1080p. Both are stated in the receipt.
- A 4K clip needs a 4K camera stream: in `VIDEO` at `4K` the session is the large preview on its
  own, because phones refuse a 4K preview beside the JPEG/RAW capture streams. `BODY` asks for the
  3840-pixel 16:9 stream; `4:3` and `1:1` ask for the largest 4:3 stream (up to 16 MP), so the
  frame is the stream's whole picture (`VideoSettings.frameSizeFor`: 4080 × 3060 gives 3060 × 4080
  and 3060 × 3060). A clip is 4K only while that stream really runs
  (`VideoSettings.frameFitsStream`); otherwise it is 1080p, the viewfinder says `1080p`, and the
  receipt's `source` names the stream it was drawn from.
- The encoder ladder in `VideoRecorder` is: the full frame, then the UHD frame for the shape, then
  1080p. The chosen codec goes first and the other codec gets one try at the full frame. The
  receipt records `wantedFrame` and `measuredFps`.
- `PhotoStore.saveClip` stages the MP4, extracts a poster frame and commits `clip.mp4`,
  `photo.jpg` and `receipt.json` by rename, exactly like a photo. Export goes to `Movies/Grain`.
- The iOS build does not record video.

## Critical meanings

- **Full resolution** means the selected advertised still JPEG size, NOT sensor RAW, not stock-camera 200 MP, and not video frames. Digital zoom/aspect cropping reduces final pixel dimensions.
- **RAW** and **HEIF** are not implemented in v0.1. Advertising HEIF support is recorded in diagnostics but does not enable capture.
- **Full-frame capture** is a recipe-baked JPEG, not a clean/unfiltered copy. An unfiltered copy cannot be reconstructed after the ISP applies a recipe. A second exposure or separately supported pipeline would be needed.
- **Zoom** is digital software framing: preview transform + matching center crop of a full, 1x source. This preserves an unzoomed source when requested. No 0.5x/telephoto capability is invented.
- **Hold neutral** requests the phone's default tone processing and auto WB for preview only. It is not RAW, not a literal original preview, and is not what a recipe capture saves.
- **Strength** changes the RGB curves only. It does not interpolate the WB preset or pretend NR is continuously variable.
- The recipe ISO inspiration values do not force sensor ISO. Auto exposure adapts to light.

## Film recipes

Four original, experimental responses: Daylight, Coast, Golden, Afterhours. They define WB presets, exposure bias, edge/noise preferences and monotonic 1D RGB tone curves. The baseline transfer is sampled sRGB; recipes perturb that transfer and are subject to calibration on the device. They are not measured reproductions of named commercial film stocks.

Silver is intentionally not shipped: independent per-channel tone curves cannot correctly turn RGB into monochrome. A supported monochrome camera effect or a dedicated color-rendering path is needed. Grain, halation and 3D LUTs are also not faked as hardware tonemap features.

## Verification

Every shot stores recipe/version, requested supported values, warnings, returned modes, returned curve where present, sensor timestamp, source/output size, crop/zoom and device information. A returned matching mode is not proof of matching pixels. The test plan requires actual still-image comparisons on the Redmi and its current firmware.

Compatibility mode explicitly omits problematic custom tone/edge/noise requests if a repeating request fails. The UI warns, and receipts state this; no JPEG filter is silently substituted.

## Storage / safety

- Atomic directory commit; no gallery entry before completion.
- Decode memory bounded by advertised capture-size ceilings; images in the gallery use sampled decoding.
- If a geometry crop fails after a valid source is written, recovery attempts to commit the full-frame recipe JPEG instead, explicitly marked FULL/recovered in the receipt and UI. If even that cannot be committed (e.g. storage full), the error is reported and staging is retained; no staging-recovery browser is implemented yet. Do not use this beta for irreplaceable shots before testing.
- Undo is a short-lived rename-to-trash operation. Trash is removed after timeout / next deletion / restart.
- Private photos are removed on app uninstall. Export important shots first.
- EXIF GPS is not copied to cropped output, and the app never requests location or adds GPS to the capture request. Exported full-frame captures retain whatever EXIF the HAL produced.

## Source modules

- `GrainStyle`: drawn line icons, double-ring shutter, ratio shapes and paper thumbnail.
- `MainActivity`: native UI, gesture controls, preferences, timer, gallery, export, undo.
- `GrainCamera`: session/lifecycle, public capability negotiation, capture-time ISP requests, timestamp pairing and receipts.
- `Recipe` / `CurveMath`: versioned experimental settings and monotonic RGB responses.
- `Framing`: pure crop/preview/focus geometry.
- `PhotoStore`: file staging/commit, EXIF, crop only, private gallery, MediaStore export, trash, clip commit.
- `VideoSettings` / `VideoClock`: video menu rows, frame geometry and clip timestamps (pure Java).
- `VideoRecorder`: MediaCodec picture + AAC sound, MediaMuxer, clip limit.
- `LivePreviewRenderer`: GPU viewfinder; its second EGL output feeds the video encoder.

No SDK, Gradle distribution or Flutter runtime is committed. GitHub Actions is the authority for Android resource linking, Java/Android compilation, lint, and APK packaging. Local syntax/math checks are not equivalent to a successful Android build.
