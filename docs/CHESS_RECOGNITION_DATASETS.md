# Chess recognition: dataset and model plan

## Goal

Recognize a physical chess position from arbitrary smartphone viewpoints and keep the internal 8x8 position hidden from the user interface. Do not assume the starting position: positions from opening, middlegame, and endgame must all be considered.

## Dataset candidates reviewed

### 1. ChessReD (primary research dataset)
- 10,800 real smartphone photographs from 100 games.
- Varying camera angles, lighting, phone cameras, and piece configurations.
- Annotations encode the 12 piece/color classes and algebraic board squares.
- Research project: https://github.com/ThanosM97/end-to-end-chess-recognition
- Dataset landing page: https://data.4tu.nl/datasets/99b5c721-280b-450b-b058-b2900b69a90f
- The official research code repository is MIT-licensed. Verify the dataset's own terms on the data portal before redistribution or commercial use.
- Important benchmark caveat: the paper reports 15.26% exact board-configuration accuracy on its challenging test set. This is a useful research baseline, not evidence of production-level reliability.

### 2. ChessReD2K piece + corner subset (secondary candidate)
- A public GitHub project describes a 2,078-image ChessReD subset with 43,149 piece annotations and 2,078 board-corner annotations.
- Project: https://github.com/alpkirisci/chess_detection_computer_vision
- Its documented pipeline uses two detectors: board corners and piece classes, then perspective rectification and mapping piece-base points to squares.
- Repository/data license must be checked before copying code or redistributing the subset; do not assume that public availability grants reuse rights.

### 3. Roboflow chess-piece dataset (supplementary only)
- One public dataset version has 292 images and 2,894 bounding-box labels across the 12 white/black piece classes.
- Dataset page: https://universe.roboflow.com/myworkspace-rudqd/chess-full-g9usp
- The page identifies it as Public Domain, but describes images captured from a fixed tripod angle and notes occlusion difficulties. Use as supplementary training data, not the sole generalization dataset.

## Additional implementation finding: official ChessReD baseline

The official ChessReD repository was inspected directly:
https://github.com/tmasouris/end-to-end-chess-recognition

Its released research model is not a YOLO-style piece detector. It uses a ResNeXt-101 backbone and predicts 64 board squares × 13 labels (12 piece/color classes plus empty) from the full image. The repository provides a PyTorch training script and a pretrained checkpoint. Its documented preprocessing uses 1024×1024 images and ImageNet-style normalization.

This is useful as a research baseline and as a source of labeled positions, but it should not be copied into the Android app blindly:
- The paper's exact-board accuracy is only 15.26% on its reported test benchmark.
- ResNeXt-101 at 1024×1024 may be too large or slow for many phones.
- Export compatibility and on-device latency have not yet been tested in this project.

Therefore, the app will not claim reliable recognition until an exported model passes our own held-out tests for different camera angles, lighting, opening/middlegame/endgame positions, and partially hidden pieces. The Android runtime choice will be finalized after testing the actual exported model. Google's current LiteRT documentation provides Android Kotlin inference APIs and CPU/GPU/NPU acceleration options: https://developers.google.com/edge/litert/android

## Proposed architecture

1. Detect the four semantic board corners (a1, h1, a8, h8) from the camera frame.
2. Estimate a homography and rectify the board to a canonical square image.
3. Detect piece classes and bounding boxes in the rectified board.
4. Map the lower/base region of each detected piece to one of 64 squares.
5. Resolve orientation using corner semantics and chess-position consistency checks.
6. Smooth observations over consecutive frames; only publish a position when confidence is sufficient.
7. Convert the accepted position to the internal ChessPosition/FEN representation.
8. Keep the virtual board internal; show only recognition status and chess guidance.

## Reliability requirements

- Never silently invent a piece or square when confidence is low.
- Expose an "uncertain / reposition camera" state instead of reporting a false position.
- Test separately on opening, middlegame, endgame, unusual piece sets, partial occlusion, glare, and oblique views.
- Split training and evaluation by game/session, not adjacent frames, to reduce leakage.
- Measure exact-position accuracy and per-piece precision/recall, not only bounding-box mAP.
- Track move history where needed: a single image cannot reliably infer side-to-move, castling rights, en-passant square, or move counters.

## Android deployment direction

Train/export a compact detector and board-corner model outside the Android app, then integrate the exported model using an Android-compatible runtime (for example, TensorFlow Lite or ONNX Runtime Mobile after validating operator support and model size). Keep camera inference on-device where feasible. Do not add a cloud inference API key to the APK.

## Implemented camera-processing step (0.3.1)

The Android project includes `BoardRectifier.kt` and the live analyzer now calls it for stable detected corners. OpenCV perspective transformation produces a square top-down grayscale board image (512×512 by default), encoded as PNG for the future piece recognizer.

Important limitations:
- The live analyzer now passes stable detected corners to the rectifier and emits a 512×512 grayscale PNG through an `onRectifiedFrame` callback at a bounded rate (up to 2.5 frames/sec). This is a normalized image-input stage, not piece inference.
- The rectified image's top-left corner is not enough to infer which player is White. Orientation must be resolved separately.
- No trained piece model, model asset, or automatic move recommendation is included in this commit.

## Current implementation status

The app currently has an internal chess-position data model and a recognizer interface, but no trained piece model is connected yet. This document records the reviewed sources and implementation plan; it does not claim that model training or Android inference is complete.

 
## Still-photo fallback (0.3.3)

The camera screen now has a CameraX still-capture path. It runs the same classical board-corner detector on the captured, rotation-corrected photo. If automatic detection does not return four corners, the user may tap the four visible board corners and rectify the selected quadrilateral. Photo detection is downscaled to a maximum 1280-pixel long edge for bounded CPU/memory use, and detected coordinates are mapped back to the original photo before rectification.

This is a usability fallback for board geometry only. It does not recognize chess pieces or prove that the detected quadrilateral is a chessboard. Manual corner selection must be checked on real devices and varied boards before the milestone is considered accepted.
