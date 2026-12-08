package com.mixpanelreactnativesessionreplay

import android.annotation.SuppressLint
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule
import com.mixpanel.android.identity.MixpanelIdentity
import com.mixpanel.android.sessionreplay.MPSessionReplay
import com.mixpanel.android.sessionreplay.MPSessionReplayInstance
import com.mixpanel.android.sessionreplay.MPSessionReplayError
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.mixpanel.android.sessionreplay.models.MPSessionReplayConfig
import com.mixpanel.android.sessionreplay.sensitive_views.AutoMaskedView
import com.mixpanel.android.sessionreplay.utils.APIConstants
import com.mixpanel.android.sessionreplay.wireframe.WireframeDebugSnapshot
import org.json.JSONObject
import org.json.JSONArray

@ReactModule(name = MixpanelReactNativeSessionReplayModule.NAME)
class MixpanelReactNativeSessionReplayModule(reactContext: ReactApplicationContext) :
  NativeMixpanelReactNativeSessionReplaySpec(reactContext) {

  override fun getName(): String {
    return NAME
  }

  @ReactMethod
  override fun initialize(token: String, distinctId: String, configJSON: String, promise: Promise) {
    try {
      if (token.isEmpty() || distinctId.isEmpty()) {
        promise.reject("INVALID_CONFIG", "Token and distinctId are required")
        return
      }

      initializeSessionReplay(configJSON, promise) { replayConfig, completion ->
        MPSessionReplay.initialize(
          reactApplicationContext,
          token,
          distinctId,
          replayConfig,
          completion
        )
      }
    } catch (e: Exception) {
      promise.reject("INITIALIZATION_ERROR", e.message, e)
    }
  }

  /**
   * Hierarchical groups: initializes for a [MixpanelIdentity] sent as JSON, typically the one
   * `mixpanel.getIdentity()` reports, so replays carry `$user_id`, `$company_id` and `$device_id`.
   */
  @ReactMethod
  override fun initializeWithIdentity(
    token: String,
    identityJSON: String,
    configJSON: String,
    promise: Promise
  ) {
    if (token.isEmpty()) {
      promise.reject("INVALID_CONFIG", "Token is required")
      return
    }
    val identity = parseIdentity(identityJSON)
    if (identity == null) {
      promise.reject("INVALID_IDENTITY", "identity requires a non-empty userId or deviceId")
      return
    }

    initializeSessionReplay(configJSON, promise) { replayConfig, completion ->
      MPSessionReplay.initialize(
        reactApplicationContext,
        token,
        identity,
        replayConfig,
        completion
      )
    }
  }

  /**
   * Parses the config, then hands it to [start], which calls whichever `MPSessionReplay.initialize`
   * overload matches how the user is named, and settles [promise] from its result.
   */
  private fun initializeSessionReplay(
    configJSON: String,
    promise: Promise,
    start: (MPSessionReplayConfig, (Result<MPSessionReplayInstance?>) -> Unit) -> Unit
  ) {
    try {
      // Parse JSON configuration
      val config = if (configJSON.isNotEmpty()) {
        try {
          JSONObject(configJSON)
        } catch (e: Exception) {
          println("Mixpanel - Failed to parse config JSON: ${e.message}")
          JSONObject()
        }
      } else {
        JSONObject()
      }

      // Configure Mixpanel Session Replay

      val replayConfig = try {
        MPSessionReplayConfig.fromJson(configJSON)
      } catch (e: Exception) {
        println("Mixpanel - Failed to parse config JSON in fromJson: ${e.message}")
        promise.reject("CONFIG_JSON_PARSE_ERROR", "Failed to parse config JSON: ${e.message}", e)
        return
      }
      println("Mixpanel - Config variable fromJson: $replayConfig")

      // `emitWireframes` is this bridge's own debug switch, not SDK configuration: the SDK's
      // `DebugOptions.wireframeEmitter` is a callback, which cannot cross as JSON, so JS sends a
      // boolean alongside it and the bridge attaches the destination the config could not carry.
      // The SDK deliberately does not model the flag, so read it from the payload.
      val emitWireframes =
        config.optJSONObject("debugOptions")?.optBoolean("emitWireframes") == true
      if (emitWireframes) {
        replayConfig.debugOptions?.let { debugOptions ->
          replayConfig.debugOptions = debugOptions.copy(wireframeEmitter = ::emitWireframeSnapshot)
        }
      }

      // Set library version and name
      APIConstants.setLibVersion(LIB_VERSION)
      APIConstants.setMpLib(MP_LIB)

      // Initialize Mixpanel Session Replay
      start(replayConfig) { result ->
        result.fold(
          onSuccess = { sessionReplayInstance ->
            // Successfully initialized
            sessionReplayInstance?.let { instance ->
              // Android clears its native declaration registry during reinitialization. React
              // does not resend unchanged props, so restore declarations cached by mounted views.
              // Kept in its own try so this step and class configuration can't skip each other.
              try {
                WireframeTextDeclarationRegistry.reapplyAll()
                SensitivityDeclarationRegistry.reapplyAll()
              } catch (e: Exception) {
                println("Mixpanel - Error restoring view declarations: ${e.message}")
              }
              try {
                // Configure AutoMaskedView categories with comprehensive React Native support
                configureSensitiveClasses(instance, replayConfig)
                println("Mixpanel - Session Replay initialized successfully with enhanced view masking")
                promise.resolve(null)
              } catch (e: Exception) {
                println("Mixpanel - Error configuring sensitive classes: ${e.message}")
                // Still resolve as initialization succeeded, but log the configuration error
                promise.resolve(null)
              }
            } ?: run {
              promise.reject(
                "INITIALIZATION_ERROR",
                "Session Replay instance is null after successful initialization"
              )
            }
          },
          onFailure = { error ->
            when (error) {
              is MPSessionReplayError.Disabled -> {
                promise.reject("SESSION_REPLAY_DISABLED", error.reason)
              }

              is MPSessionReplayError.InitializationError -> {
                promise.reject("INITIALIZATION_ERROR", error.cause.message, error.cause)
              }

              else -> {
                promise.reject(
                  "UNKNOWN_ERROR",
                  "An unknown error occurred during initialization",
                  error
                )
              }
            }
          }
        )
      }
    } catch (e: Exception) {
      promise.reject("INITIALIZATION_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun startRecording(recordingSessionsPercent: Double, promise: Promise) {
    try {
      MPSessionReplay.getInstance()?.startRecording(sessionsPercent = recordingSessionsPercent)
      promise.resolve(null)
    } catch (e: Exception) {
      promise.reject("START_RECORDING_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun stopRecording(promise: Promise) {
    try {
      MPSessionReplay.getInstance()?.stopRecording()
      promise.resolve(null)
    } catch (e: Exception) {
      promise.reject("STOP_RECORDING_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun isRecording(promise: Promise) {
    try {
      val recording = MPSessionReplay.getInstance()?.isRecording() ?: false
      promise.resolve(recording)
    } catch (e: Exception) {
      promise.reject("IS_RECORDING_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun identify(distinctId: String, promise: Promise) {
    try {
      if (distinctId.isEmpty()) {
        promise.reject("INVALID_DISTINCT_ID", "distinctId is required")
        return
      }

      MPSessionReplay.getInstance()?.identify(distinctId)
      promise.resolve(null)
    } catch (e: Exception) {
      promise.reject("IDENTIFY_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun identifyWithIdentity(identityJSON: String, promise: Promise) {
    try {
      val identity = parseIdentity(identityJSON)
      if (identity == null) {
        promise.reject("INVALID_IDENTITY", "identity requires a non-empty userId or deviceId")
        return
      }

      MPSessionReplay.getInstance()?.identify(identity)
      promise.resolve(null)
    } catch (e: Exception) {
      promise.reject("IDENTIFY_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun getReplayId(promise: Promise) {
    try {
      val replayId = MPSessionReplay.getInstance()?.getReplayId()
      promise.resolve(replayId)
    } catch (e: Exception) {
      promise.reject("GET_REPLAY_ID_ERROR", e.message, e)
    }
  }

  @ReactMethod
  override fun flush(promise: Promise) {
    try {
      MPSessionReplay.getInstance()?.flush(onComplete = {
        promise.resolve(null)
      }) ?: promise.resolve(null)
    } catch (e: Exception) {
      promise.resolve(null)
    }
  }

  /**
   * Forwards one captured wireframe to JavaScript as JSON.
   *
   * The snapshot crosses as a string rather than a `WritableMap` because
   * [WireframeDebugSnapshot.toJson] already exists and is the same shape iOS sends —
   * building a map here would make the bridge a third place the shape could drift.
   *
   * Called on the SDK's debug scope, off the main thread, once per captured frame.
   * Delivery is best-effort: during teardown or a reload there is no JS runtime to emit
   * into, and a debug aid must never take down the host app, so failures are logged and
   * dropped.
   */
  private fun emitWireframeSnapshot(snapshot: WireframeDebugSnapshot) {
    try {
      if (!reactApplicationContext.hasActiveReactInstance()) return
      reactApplicationContext
        .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
        .emit(WIREFRAME_EVENT, snapshot.toJson())
    } catch (e: Exception) {
      println("Mixpanel - Failed to deliver wireframe snapshot to JS: ${e.message}")
    }
  }

  /**
   * Required by `NativeEventEmitter` on a TurboModule. No-ops here: events go out over
   * [DeviceEventManagerModule.RCTDeviceEventEmitter], which broadcasts without per-listener
   * registration. iOS inherits real implementations from `RCTEventEmitter`.
   */
  @ReactMethod
  override fun addListener(eventName: String) = Unit

  @ReactMethod
  override fun removeListeners(count: Double) = Unit

  /**
   * Safely configure sensitive classes for comprehensive React Native view masking
   * Supports both old and new React Native architectures with crash prevention
   */
  private fun configureSensitiveClasses(
    mpInstance: MPSessionReplayInstance,
    config: MPSessionReplayConfig
  ) {
    // Always mask input text classes to protect user input fields
    configureInputTextClasses(mpInstance)

    if (config.autoMaskedViews.contains(AutoMaskedView.Text)) {
      configureTextClasses(mpInstance)
    }

    if (config.autoMaskedViews.contains(AutoMaskedView.Image)) {
      configureImageClasses(mpInstance)
    }

    if (config.autoMaskedViews.contains(AutoMaskedView.Web)) {
      configureWebClasses(mpInstance)
    }
  }

  /**
   * Configure text display view classes for masking
   */
  private fun configureTextClasses(mpInstance: MPSessionReplayInstance) {
    val textClasses = listOf(
      // React Native specific text display views
      "com.facebook.react.views.text.ReactTextView",
      "com.facebook.react.views.text.ReactTextAnchorView",

      // New Architecture (Fabric) text display views
      "com.facebook.react.fabric.views.text.ReactTextView"
    )

    textClasses.forEach { className ->
      safeAddSensitiveClass(mpInstance, className, "Text")
    }
  }

  /**
   * Configure text input view classes for masking
   */
  private fun configureInputTextClasses(mpInstance: MPSessionReplayInstance) {
    val inputTextClasses = listOf(
      // React Native specific text input views
      "com.facebook.react.views.textinput.ReactEditText",

      // New Architecture (Fabric) text input views
      "com.facebook.react.fabric.views.textinput.ReactEditText"
    )

    inputTextClasses.forEach { className ->
      safeAddSensitiveClass(mpInstance, className, "Input Text")
    }
  }

  /**
   * Configure image-related view classes for masking
   */
  private fun configureImageClasses(mpInstance: MPSessionReplayInstance) {
    val imageClasses = listOf(
      // React Native specific image views
      "com.facebook.react.views.image.ReactImageView",
      "com.facebook.react.views.text.frescosupport.FrescoBasedReactTextInlineImageSpan",

      // New Architecture (Fabric) image views
      "com.facebook.react.fabric.views.image.ReactImageView",

      // Common third-party image libraries
      "com.facebook.drawee.view.SimpleDraweeView"
    )

    imageClasses.forEach { className ->
      safeAddSensitiveClass(mpInstance, className, "Image")
    }
  }

  /**
   * Configure web-related view classes for masking
   */
  private fun configureWebClasses(mpInstance: MPSessionReplayInstance) {
    val webClasses = listOf(
      // React Native WebView (community package)
      "com.reactnativecommunity.webview.RNCWebView",
      "com.reactnativecommunity.webview.RNCWebViewManager.RNCWebView",

      // Legacy React Native WebView
      "com.facebook.react.views.webview.ReactWebView",

      // New Architecture (Fabric) web views
      "com.facebook.react.fabric.views.webview.ReactWebView"
    )

    webClasses.forEach { className ->
      safeAddSensitiveClass(mpInstance, className, "Web")
    }
  }

  /**
   * Safely add a sensitive class with comprehensive error handling
   * Prevents crashes from ClassNotFoundException or other reflection issues
   */
  private fun safeAddSensitiveClass(
    mpInstance: MPSessionReplayInstance,
    className: String,
    category: String
  ) {
    try {
      val clazz = Class.forName(className)
      mpInstance.addSensitiveClass(clazz)
      println("Mixpanel - Successfully added $category class: $className")
    } catch (e: ClassNotFoundException) {
      // Class not found - this is expected for architecture-specific or optional classes
      println("Mixpanel - $category class not available (expected): $className")
    } catch (e: NoClassDefFoundError) {
      // Missing dependencies - log but don't crash
      println("Mixpanel - $category class dependencies not available: $className - ${e.message}")
    } catch (e: LinkageError) {
      // Linking issues - log but don't crash
      println("Mixpanel - $category class linking error: $className - ${e.message}")
    } catch (e: Exception) {
      // Any other reflection-related issues
      println("Mixpanel - Unexpected error adding $category class $className: ${e.message}")
    }
  }

  companion object {
    const val NAME = "MixpanelReactNativeSessionReplay"
    const val LIB_VERSION = "2.1.0"
    const val MP_LIB = "react-native-sr"

    /** Must match `WIREFRAME_EVENT` in `src/index.tsx` and `supportedEvents` on iOS. */
    const val WIREFRAME_EVENT = "MixpanelSessionReplayWireframe"

    /**
     * Reads `{"userId", "companyId", "deviceId"}` sent by JS, mapping missing, null, empty and
     * non-string values to null. Returns null when the JSON is malformed or names neither a user nor a device.
     * The constructor that takes a device id is restricted to Mixpanel's own libraries, which this
     * module is.
     */
    @SuppressLint("RestrictedApi")
    internal fun parseIdentity(identityJSON: String): MixpanelIdentity? {
      val json = try {
        JSONObject(identityJSON)
      } catch (e: Exception) {
        println("Mixpanel - Failed to parse identity JSON: ${e.message}")
        return null
      }
      // Only non-empty strings count, like JS. JSON null (`JSONObject.NULL`) and non-string values
      // are treated as absent, which avoids `optString` turning null into "null" on Android.
      fun field(name: String): String? =
        (json.opt(name) as? String)?.takeIf { it.isNotEmpty() }

      val identity = MixpanelIdentity(field("userId"), field("companyId"), field("deviceId"))
      return if (identity.userId == null && identity.deviceId == null) null else identity
    }
  }
}
