# AndroidTacticalAssaultKit-CIV

> **Modified version.** This fork was modified by Faucon Systems in December 2026 to add experimental night display modes for use around night vision devices. It is not an official TAK Product Center release. The original ATAK-CIV README continues [below](#upstream-atak-civ).

## Night display modes (experimental)

This fork adds a **Night colour filter** to ATAK-CIV 5.5.1.10. The aim is a screen that gives off as little light as possible in the bands that matter at night, while staying readable. There are two modes, because the two situations pull in opposite directions:

| Mode | What it does | Intended for |
|---|---|---|
| **Goggle** | Whole screen in green, red channel fully off | Use around image-intensifier night vision, which is most sensitive to red and near-infrared |
| **Dark-adapted** | Whole screen in red only, green and blue fully off | Preserving unaided night vision |

> **Status:** these modes have only been run on an Android emulator. They have not yet been viewed through a night vision device. Do not rely on them for light discipline until that testing is done. **We are looking for testers with night vision devices**; see [NIGHT_MODES.md](NIGHT_MODES.md#testers-wanted-night-vision-devices).

### The same scene in each mode

| Filter off | Goggle | Dark-adapted |
|---|---|---|
| ![Filter off](docs/night-modes/day.png) | ![Goggle mode](docs/night-modes/goggle.png) | ![Dark-adapted mode](docs/night-modes/dark-adapted.png) |

Emulator screenshots of one test scene: four markers (friendly, hostile, neutral, unknown), a solid line, a dashed line and a filled area over satellite imagery.

### What changes while a mode is on

| Filter off | Goggle | Dark-adapted |
|---|---|---|
| ![Detail, filter off](docs/night-modes/detail-day.png) | ![Detail, Goggle mode](docs/night-modes/detail-goggle.png) | ![Detail, Dark-adapted mode](docs/night-modes/detail-dark-adapted.png) |

- **One colour everywhere:** the map, map widgets, toolbar, settings screens and ATAK dialogs are all redrawn in the single colour.
- **Outline symbols:** 2525 symbols become a bright outline on a black body. With colour gone, the frame shape carries the affiliation, and brightness is tiered: hostile brightest, then unknown, friendly and neutral.
- **Bright-core lines:** solid lines become a thin white core inside a wider dim band, so the line stays sharp with fewer fully lit pixels.
- **Thinner fills:** shape fills drop to 35% of their normal opacity.
- **Dimmed imagery:** map imagery is darkened by 80% underneath the symbols and lines.
- **No system bars:** Android's status and navigation bars are hidden, because the app cannot recolour them.

Settings screens and dialogs follow the mode too:

![Settings screen in Dark-adapted mode](docs/night-modes/settings-dark-adapted.png)

### Trying it

Build the `civDebug` variant from the `macos-source-build` branch, then go to Settings → Display Preferences → Basic Display Settings → **Night colour filter**.

Known limits, the full tester checklist and a list of the changed files are in [NIGHT_MODES.md](NIGHT_MODES.md). Report results by [opening an issue](https://github.com/FauconDracon/atak-civ/issues/new).

## Upstream ATAK-CIV

This repository contains the source code for the Android Tactical Assault Kit for Civilian Use (ATAK-CIV), the official geospatial-temporal and situational awareness tool used by the US Government. ATAK-CIV is managed by the Tactical Assault Kit Configuration Steering Board (TAK CSB) and is designed for use by federal employees. 

This website's source code is made available to the open source community with the hope that community contributions will improve functionality, add features, and mature this work.

## Dependencies
ATAK-CIV makes use of many open source libraries as dependencies. While each of these has a license that allows for use within ATAK-CIV, be sure to check that their license authorizes your particular use. A list of all dependencies and the license that binary/source is distributed under can be found in [THIRDPARTY.md](THIRDPARTY.md).

## Contributing
For details on setting up your development environment and contributing to this project, see [CONTRIBUTING.md](CONTRIBUTING.md).

## License
As part of the TAK CSB's goal of bringing technology industry practices to the U.S. Department of Defense, we welcome contributions to this repository from the open source community. If you are interested in contributing to this project, please review CONTRIBUTING.md and LICENSE.md. Those files describe how to contribute to this work. A list of contributors to this project is maintained in CONTRIBUTORS.md.

Works created by U.S. Federal employees as part of their jobs typically are not eligible for copyright in the United States. In places where the contributions of U.S. Federal employees are not eligible for copyright, this work is in the public domain. In places where it is eligible for copyright, such as some foreign jurisdictions, this work is licensed as described in LICENSE.md.
