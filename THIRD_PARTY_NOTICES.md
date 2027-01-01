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
