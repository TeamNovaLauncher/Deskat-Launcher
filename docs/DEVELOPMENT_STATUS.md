# Development status

Last updated: 2026-12-30

## Current baseline

- [x] Repository baseline inspected.
- [x] Android launcher foundation selected and pinned as a Git submodule.
- [x] GPL-3.0 license and third-party notices added.
- [x] Reproducible Deskat Android branding patch added.
- [x] Android ARM64 CI build workflow added.
- [ ] Verify the first CI build and resolve upstream/toolchain integration issues.
- [ ] Replace the inherited Android home screen with the Deskat UI.
- [ ] Implement Smart Boost with compatibility metadata, backups, and rollback.
- [ ] Implement Fix It with structured diagnostics, safe repair plans, and post-repair verification.
- [ ] Implement free, non-purchasable cosmetic rewards and local inventory.
- [ ] Implement secure account storage and Microsoft OAuth configuration.
- [ ] Build the Windows desktop client and its native game/runtime adapter.
- [ ] Add automated tests for installation, repair, mod compatibility, and persistence.
- [ ] Publish signed releases with corresponding source code.

## Platform reality

The selected Android foundation contains Android-specific activities, JNI code, native libraries, Java runtime packaging, and rendering integration. It cannot simply be compiled as a Windows EXE. Windows requires a separate desktop application and platform adapter; shared code should be extracted behind platform-neutral interfaces rather than pretending the Android backend is portable.

## Safety and data integrity

- Repair operations must create backups before modifying user data.
- Worlds, screenshots, resource packs, and user-created files are never deleted automatically.
- Mod disabling must be reversible.
- Downloaded artifacts must be validated against trusted metadata where available.
- Optimization recommendations must be tied to exact Minecraft, loader, and dependency compatibility.
- Performance claims require measurements on real devices.
