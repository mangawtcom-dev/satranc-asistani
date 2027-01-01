# Third-party notices

## Let It Chessify — Android physical-board recognition components

This application includes adapted Kotlin source code and model assets from:
https://github.com/shivanshbtr/Let-It-Chessify-apk

Upstream revision: 914d6f83cfaf76c2657965c83b96f3d9572ed65c

The upstream repository is distributed under the MIT License. The full license text is stored in `THIRD_PARTY_LICENSES/Let-It-Chessify-MIT.txt`.

Adapted source areas include ONNX Runtime corner detection, piece detection, physical piece classification, board mapping, grid refinement, preprocessing, and FEN conversion. The project package and integration layer have been adapted for this application.

The model files are downloaded by the GitHub Actions workflow from the pinned upstream revision. The workflow checks each downloaded file against its Git blob SHA before packaging. Model accuracy on this application's camera, board, lighting, and piece set has not yet been independently validated.

## Chesslib — legal chess move rules

This application uses Chesslib 1.3.7 for legal move generation, position transitions, castling and en-passant state management:
https://github.com/bhlangonijr/chesslib

Chesslib is distributed under the Apache License 2.0. The complete license text is stored in `THIRD_PARTY_LICENSES/Chesslib-Apache-2.0.txt`.

Stockfish is not yet bundled in this milestone.


## Stockfish 19 — UCI chess engine

The Android app packages Stockfish 19 as a separate executable and communicates with it through the Universal Chess Interface (UCI). The engine is not linked into the Kotlin application process.

- Upstream Stockfish release: `sf_19`, official source commit `edb0d9db6731067ec50ce619ff372b463bc4dd5d`.
- Corresponding Android source and reproducible build wrapper: https://github.com/bokaranovic/kibitz-stockfish/tree/9aeb8ab3c53989cae0baf1d13b32dbcb77454f1a
- Pinned source/build revision used by CI: `9aeb8ab3c53989cae0baf1d13b32dbcb77454f1a`.
- License: GNU General Public License version 3.0. Full text: `THIRD_PARTY_LICENSES/Stockfish-GPL-3.0.txt`.
- NNUE evaluation network: `nn-1a298aa575a0.nnue`; downloaded from the Stockfish network endpoint and SHA-256 verified by CI.

The engine is built for Android ARM64 and ARMv7 and is launched as a separate process. The corresponding source repository contains the Stockfish source and the CMake/build scripts used to produce the packaged executables. The Stockfish engine is provided without warranty; see the GPL-3.0 license.
