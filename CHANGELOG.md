# Changelog

## [v2.1.1](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v2.1.1) (2026-12-08)

### Fixes
- apply the Android sensitive prop on first mount, before init, and when removed ([#101](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/101))

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v2.1.0...v2.1.1)

## [v2.1.0](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v2.1.0) (2026-11-02)

### Features
- support Swift Package Manager on React Native 0.88+ ([#95](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/95))

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v2.0.1...v2.1.0)

## [v2.0.1](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v2.0.1) (2026-10-19)

### Fixes
- report the package version as $lib_version ([#89](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/89))

### Chores
- bump Android Session Replay SDK to 1.6.0 ([#92](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/92))

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v2.0.0...v2.0.1)

## [v2.0.0](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v2.0.0) (2026-10-13)

### Breaking Changes ([#87](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/87))
- **iOS 15.0 minimum.** The iOS Session Replay SDK is now 2.0.0, which requires iOS 15.0 to meet Xcode 27's minimum deployment target. Need iOS 13–14? Stay on 1.x and build with Xcode 26.
- **React Native 0.76 minimum.** Earlier React Native versions set an iOS floor below 15.0 (0.71–0.75) or don't provide the `min_ios_version_supported` helper this podspec uses (0.70).
- **`MixpanelSwiftCommon` 2.0.** SDK 2.0.0 depends on `MixpanelSwiftCommon ~> 2.0`. Apps that also use `mixpanel-react-native` must upgrade it to 4.0.0 or later; earlier releases pin `MixpanelSwiftCommon` 1.x and `pod install` will fail to resolve.

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v1.4.1...v2.0.0)

## [v1.4.1](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v1.4.1) (2026-10-08)

### Fixes
- Bumped Mixpanel iOS Session Replay SDK to 1.6.1 ([#84](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/84))

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v1.4.0...v1.4.1)

## [v1.4.0](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v1.4.0) (2026-09-17)

### Features
- wireframes (beta) ([#81](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/81))

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v1.3.0...v1.4.0)

## [v1.3.0](https://github.com/mixpanel/mixpanel-react-native-session-replay/tree/v1.3.0) (2026-06-10)

### Features
- add data residency / custom server URL support ([#72](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/72))
- add support for Debug Overlay ([#63](https://github.com/mixpanel/mixpanel-react-native-session-replay/pull/63))

[Full Changelog](https://github.com/mixpanel/mixpanel-react-native-session-replay/compare/v1.0.1...v1.3.0)

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.2] - 2025-10-08

### Added
- Initial public release of Mixpanel React Native Session Replay
- Session recording with native iOS and Android implementations
- `initialize()` method to set up session replay with configuration
- `startRecording()` method to manually start recording
- `stopRecording()` method to stop current recording session
- `isRecording()` method to check recording status (Android support)
- `identify()` method to update distinct ID after initialization
- `MPSessionReplayConfig` for configurable recording options:
  - WiFi-only transmission mode
  - Recording sessions percentage (sampling)
  - Auto-masked views configuration
  - Auto-start recording option
  - Configurable flush interval
  - Debug logging toggle
- Privacy features with automatic masking for sensitive data
- Support for React Native New Architecture (Turbo Modules)
- Cross-platform support for iOS 13+ and Android API 21+

### Changed
- Package scoped under `@mixpanel` organization
- Package set to public access for npm publishing

### Fixed
- TypeScript type definitions for all public APIs
- Native module registration for both platforms
