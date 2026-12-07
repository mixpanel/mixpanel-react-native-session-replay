# Mixpanel React Native Session Replay

##### _November 02, 2026_ - [v2.1.0](https://github.com/mixpanel/mixpanel-react-native-session-replay/releases/tag/v2.1.0)

Official React Native turbo module for Mixpanel Session Replay. Capture and analyze user interactions in your mobile app by bridging Mixpanel's native iOS and Android session replay SDKs to React Native.

## Features

- 🎥 **Session Recording** - Capture user interactions and screen recordings
- 🔒 **Privacy First** - Built-in data masking for sensitive information
- ⚡ **High Performance** - Native implementation with minimal JavaScript overhead
- 🎯 **Selective Recording** - Configurable sampling rates and recording controls
- 📱 **Cross Platform** - Unified API for both iOS and Android
- 🏗️ **Dual Architecture Support** - Works with both old (Bridge) and new (Turbo Module) React Native architectures

## Installation

```sh
npm install @mixpanel/react-native-session-replay
```

or

```sh
yarn add @mixpanel/react-native-session-replay
```

### Platform Setup

#### iOS
Your project must target iOS 15 or later. Link the native module with Swift Package Manager (recommended) or CocoaPods (deprecated).

**Swift Package Manager** (recommended; `@mixpanel/react-native-session-replay` 2.1.0+ on React Native 0.88+). The package ships a `Package.swift` that React Native's SwiftPM autolinking picks up, so no extra configuration is needed. Opt your app into SwiftPM from its ios folder:

```sh
npx react-native spm --deintegrate
```

`--deintegrate` removes CocoaPods from the project, and `npx react-native spm deinit` reverses the change. After a fresh clone, and in CI, run `npx react-native spm` once before building, as you would `pod install`. React Native's SwiftPM support is still experimental; see the [React Native 0.88 release notes](https://reactnative.dev/blog/2026/10/19/react-native-0.88#experimental-swift-package-manager-support) for its current limitations.

The package pins the [Session Replay iOS SDK](https://github.com/mixpanel/mixpanel-ios-session-replay-package) to the exact version each release is tested with. If your app also depends on `mixpanel-ios-session-replay-package` directly, use the version in [`ios/Package.swift`](ios/Package.swift), or Swift Package Manager won't be able to resolve your packages.

**CocoaPods** (deprecated). The SDK dependencies are added through CocoaPods:

```sh
cd ios && pod install
```

> [!WARNING]
> CocoaPods support is deprecated and will be removed in a future major version of the SDK, after November 2027. That release will also raise the minimum supported React Native version to 0.89. We recommend switching to Swift Package Manager.

#### Android
Dependencies are automatically added through Gradle. Requirements:
- Minimum Android SDK 21+
- Kotlin support enabled

## Quick Start

```typescript
import {
  MPSessionReplay,
  MPSessionReplayConfig,
  MPSessionReplayMask,
} from '@mixpanel/react-native-session-replay';

// Initialize session replay
const config = new MPSessionReplayConfig({
  wifiOnly: false,
  recordingSessionsPercent: 100,
  autoStartRecording: true,
  autoMaskedViews: [MPSessionReplayMask.Image, MPSessionReplayMask.Text],
  flushInterval: 5,
  enableLogging: true,
});

await MPSessionReplay.initialize(token, distinctId, config).catch((error) => {
  console.error('Initialization error:', error);
});

// Control recording
await MPSessionReplay.startRecording();
await MPSessionReplay.stopRecording();

// Check recording status
const recording = await MPSessionReplay.isRecording();
```

## Configuration

### MPSessionReplayConfig

```typescript
class MPSessionReplayConfig {
  wifiOnly: boolean;                         // Only transmit on WiFi (default: true)
  recordingSessionsPercent: number;          // Sampling rate 0-100 (default: 100)
  autoMaskedViews: MPSessionReplayMask[];    // Views to auto-mask (default: all)
  autoStartRecording: boolean;               // Start recording automatically (default: true)
  flushInterval: number;                     // Flush interval in seconds (default: 10)
  enableLogging: boolean;                    // Enable verbose logging (default: false)
}
```

### Configuration Options

#### wifiOnly
Controls whether replay events are sent only over WiFi.

- **true** - Events are flushed only when connected to WiFi. Without WiFi, events are queued in memory and will be lost if the app is killed before WiFi becomes available.
- **false** - Events are flushed over any network connection, including cellular.
- **Default:** `true`

#### recordingSessionsPercent
Sets the sampling rate for automatic session recording.

Accepts values from 0 to 100, representing the percentage of sessions that will automatically start recording.

- **0** - No automatic recording
- **100** - Record all sessions
- **Default:** `100`
- **Note:** This only applies to automatic recording. Manual calls to `startRecording()` are not affected.

#### autoMaskedViews
Specifies which view types are automatically masked by the SDK.

By default, the SDK masks image, text, web, and map views (iOS only). You can customize this behavior through configuration.

#### autoStartRecording
Determines whether recording starts automatically on initialization.

- **true** - Recording starts automatically when initialized. The SDK stops and restarts recording as the app moves between background and foreground. Each new session uses `recordingSessionsPercent` to determine if recording should begin.
- **false** - Recording only starts when you explicitly call `startRecording()`.
- **Default:** `true`

#### flushInterval
Sets how often screenshots are sent to Mixpanel, in seconds.

Screenshots are collected in batches of 10 and sent after each flush interval. Adjust this value to control how quickly screenshots are uploaded.

- **Default:** `10` seconds

#### enableLogging
Enables debug logging for development and troubleshooting.

- **true** - Prints verbose debug logs including internal events, configuration status etc...
- **false** - No logs from the Session Replay SDK will be printed.
- **Default:** `false`

## API Methods

### MPSessionReplay.initialize(token: string, distinctId: string, config: MPSessionReplayConfig): Promise<void>
Initializes the session replay system with your configuration. Checks remote settings to confirm recording is enabled, then creates a new session replay instance. Any existing instance is deinitialized first.

**Returns:** Promise that resolves when initialization completes successfully.

**Throws:** Error if initialization fails.

### MPSessionReplay.startRecording(): Promise<void>
Manually starts session recording. Has no effect if recording is already active.

Recording continues until you stop it manually or the app moves to the background.

### MPSessionReplay.stopRecording(): Promise<void>
Stops the current recording session and performs cleanup.

### MPSessionReplay.isRecording(): Promise<boolean>
Returns whether recording is currently active.

### MPSessionReplay.identify(distinctId: string): Promise<void>
Updates the distinct ID for session replays after initialization.

**Best practice:** Call `identify()` on the main Mixpanel SDK first, then call it on the Session Replay SDK. This ensures users are properly merged.

## Privacy & Data Masking
The SDK automatically masks sensitive information to protect user privacy. Text input fields are always masked and cannot be disabled.

Session Replay provides two approaches to protect sensitive data: automatic masking and manual masking.

### Automatic Masking
Configure which view types are automatically masked during initialization:
- Images
- Text elements
- WebView content
- Apple Maps (iOS only)

```tsx
import { MPSessionReplayConfig } from '@mixpanel/react-native-session-replay';

const config = new MPSessionReplayConfig({
  autoMaskedViews: [
    MPSessionReplayMask.Text,   // Masks all text
    MPSessionReplayMask.Image,  // Masks all images
    MPSessionReplayMask.Web,    // Masks all WebViews
    MPSessionReplayMask.Map,    // Masks map views (iOS only)
  ],
});
```

**Default Behavior:** All view types are masked by default for maximum privacy.

### Manual Masking with MPSessionReplayView

Use the `MPSessionReplayView` wrapper component for granular control over what gets masked:

```tsx
import { MPSessionReplayView } from '@mixpanel/react-native-session-replay';

// Mask sensitive content
<MPSessionReplayView sensitive={true}>
  <Text>Credit card Number: {ccn}</Text>
  <Text>Social Security Number: {ssn}</Text>
</MPSessionReplayView>

// Explicitly mark content as safe (unmasked)
<MPSessionReplayView sensitive={false}>
  <Text>Public information that should always be visible</Text>
</MPSessionReplayView>
```

Without the `sensitive` prop, or after it is removed, content inside the wrapper follows automatic masking. Text inputs are always masked, even inside `sensitive={false}`.

## Example App

Test the integration using the example app:

```sh
# Install dependencies
yarn

# Start Metro bundler
yarn example start

# Run on iOS
yarn example ios

# Run on Android
yarn example android
```

## Requirements

- React Native 0.76 or higher
- iOS 15.0 or higher
- Android API Level 21 or higher

### iOS support policy

We add support for each new Xcode's minimum deployment target promptly after its release, and drop the previous minimum only when Apple's App Store SDK requirement forces it.

Version 2.x requires iOS 15.0+ and React Native 0.76+, and builds with Xcode 26 or Xcode 27. If you need to support older iOS versions, stay on 1.x and build with Xcode 26. 1.x receives security and critical fixes until Apple requires the iOS 27 SDK for App Store submissions (April 2027).

## Architecture Support

This module supports both the old and new React Native architectures:
- ✅ **Old Architecture (Bridge)** - Full support for traditional React Native apps
- ✅ **New Architecture (Turbo Module)** - Optimized for React Native's new architecture

The module automatically detects and uses the appropriate architecture at runtime, providing seamless compatibility regardless of your app's configuration.

## Contributing

See our [contributing guide](CONTRIBUTING.md) to learn how to contribute and understand the development workflow.

## License

MIT

[![Ask DeepWiki](https://deepwiki.com/badge.svg)](https://deepwiki.com/mixpanel/mixpanel-react-native-session-replay)
