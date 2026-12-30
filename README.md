# Deskat Launcher

Deskat Launcher is an open-source Minecraft: Java Edition launcher project targeting Android first, with a separate Windows desktop client planned.

> **Development status:** early development. The Android game-launching foundation is being integrated and branded. Windows support, the custom Deskat interface, Smart Boost, Fix It, Cases, and the shared account/economy services are not yet complete. Builds from this branch are development builds, not a stable release.

## Project goals

- Real Minecraft Java Edition installation and launch on supported Android devices.
- Version and mod-loader management.
- Runtime and graphics-backend management.
- Diagnostics, safe repair, and reversible optimization.
- A custom Deskat interface, themes, and accessibility options.
- A separate Windows desktop client using shared domain logic where practical.

## Android development build

Requirements: Git, Python 3, JDK 17, Android SDK, Android NDK 27.0.12077973, and CMake.

Clone with the pinned source dependency:

```bash
git clone --recurse-submodules https://github.com/TeamNovaLauncher/Deskat-Launcher.git
cd Deskat-Launcher
python3 scripts/apply-deskat-branding.py vendor/FCL
cd vendor/FCL
./gradlew :FCL:assemblefordebug -Darch=arm64 --no-daemon
```

The APK is produced under `vendor/FCL/FCL/build/outputs/apk/fordebug/`.

The CI workflow builds the ARM64 Android development APK. It does not publish a signed production release.

## Repository layout

- `vendor/FCL` — pinned Android Minecraft runtime/launcher foundation, included as a Git submodule.
- `scripts` — reproducible branding and build preparation.
- `docs` — architecture, status, and development notes.
- `.github/workflows` — automated Android build.

## Licensing

This project is distributed under GPL-3.0. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for source notices and third-party component information. The project name and visual identity are Deskat Launcher; third-party copyright and license notices remain intact.

Minecraft is a trademark of Mojang Studios. Deskat Launcher is an independent community project and is not affiliated with or endorsed by Mojang or Microsoft.
