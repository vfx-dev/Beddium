# Changelog

## [1.3.0] - 2026-12-25

### Changed

- Updated to Celeritas Core 2.6.0-dev.3

### Added

- Raster Chunk Occlusion Culling (from new celery)
- Instant block breaking option (no ghost blocks??)

### Fixed

- Certain config options not applying

## [1.2.5] - 2026-07-13

### Added

- Config options for culling

### Fixed

- Certain config options not applying

## [1.2.4] - 2026-05-05

### Fixed

- Crash with ASJCore ([#41](https://github.com/vfx-dev/Beddium/pull/41))

## [1.2.3] - 2026-03-23

### Fixed

- FastFog breaking when Y>=128 ([#29](https://github.com/vfx-dev/Beddium/issues/29))

## [1.2.2] - 2025-3-3

### Changed

- No longer crashes game on serverside

## [1.2.1] - 2025-12-20

### Changed

- Improvements to profiling

### Added

- Integration with MEGATrace profiling

## [1.2.0] - 2025-12-02

### Changed

- Updated localizations ([huihiuhuai/Update zh_CN.lang#26](https://github.com/vfx-dev/Beddium/pull/26))
- Improved fast fog, now works correctly with Chromaticraft
- Debug config is now disabled by default
- Conservative Animated Textures are now enabled by default

### Added

- Optional Tessellator locking to help debug misbehaving mods
- Support for FlenixCities

### Removed

- Better Mipmaps Module was removed as it was buggy and unfinished. Use the FalseTweaks one instead.

## [1.1.1] - 2025-11-29

### Added

- Basic support for iChun's Door mod, half-fixing ([#14](https://github.com/vfx-dev/Beddium/issues/14))

## [1.1.0] - 2025-11-29

### Changed

- Improved the implementation of fast fog, now with better mod compat

### Added

- Added a fog bias config when using ChunkDrawMode=Fast, which can pull in the fog and reduce pop-in

## [1.0.7] - 2025-11-24

### Changed

- Switched to using USE_VANILLA_COLOR_FORMAT

## [1.0.6] - 2025-11-24

### Added

- Config option for Always Translucent Sprites

## [1.0.5] - 2025-11-13

## Fixed

- Netherlicious blocks causing flickering

## [1.0.4] - 2025-09-28

### Changed

- perf: Fast fog tracking
- chore: Fix UseMultiDrawIndirect lang path

## [1.0.3] - 2025-09-26

### Fixed

- Gracefully handle exceptions thrown from block render code
- Ensure shutdown on world leave

## [1.0.2] - 2025-09-26

### Added

- Compatibility for swansong 1.2.0 shader enable/disable

## [1.0.1] - 2025-09-23

### Added

- zh_CN translations
- Warning popup when trying to use java 8 build on java 21

## [1.0.0] - 2025-09-20

_Initial release._