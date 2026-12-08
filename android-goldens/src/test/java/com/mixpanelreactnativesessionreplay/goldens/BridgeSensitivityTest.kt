package com.mixpanelreactnativesessionreplay.goldens

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.facebook.react.views.text.ReactTextView
import com.mixpanel.android.sessionreplay.sensitive_views.AutoMaskedView
import com.mixpanel.android.sessionreplay.sensitive_views.SensitiveViewManager
import com.mixpanelreactnativesessionreplay.MixpanelSessionReplayView
import com.mixpanelreactnativesessionreplay.MixpanelSessionReplayViewManager
import com.mixpanelreactnativesessionreplay.SensitivityDeclarationRegistry
import com.mixpanelreactnativesessionreplay.goldens.ReactNativePaparazziHarness.Companion.addReactChild
import com.mixpanelreactnativesessionreplay.goldens.ReactNativePaparazziHarness.Companion.at
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The `sensitive` prop end to end on Android: the bridge's real view manager and view, through
 * the SDK's real mask walk, over a React Native view tree.
 *
 * `SensitivityDeclarationTest` in `android/src/test` pins the declaration's state machine with
 * callbacks. These pin what reaches the pixels: that the prop lands in the SDK's view sets,
 * leaves them when it is removed or the view is dropped, and survives a re-initialize. Each case
 * asserts whether the screenshot would paint a mask over one wrapped `<Text>`.
 *
 * No case calls `MPSessionReplay.initialize`, so every prop here arrives before an instance
 * exists, which is the case the bridge used to drop.
 */
class BridgeSensitivityTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val harness by lazy { ReactNativePaparazziHarness(paparazzi) }
    private val manager = MixpanelSessionReplayViewManager()

    @Before
    fun setUp() {
        ReactNativePaparazziHarness.resetMaskingState()
        ReactNativePaparazziHarness.prepareReactNative(paparazzi.context)
        SensitivityDeclarationRegistry.clearForTests()
    }

    @After
    fun tearDown() {
        SensitivityDeclarationRegistry.clearForTests()
        ReactNativePaparazziHarness.resetMaskingState()
    }

    // ---- Helpers ---------------------------------------------------------------------------

    /** `<MPSessionReplayView><Text>…</Text></MPSessionReplayView>`, built once per case. */
    private fun wrapper(context: Context) = MixpanelSessionReplayView(context).apply {
        addReactChild(ReactTextView(context).apply { text = "Wrapped text" }, 0, 0, 240, 22)
    }

    /** Whether any mask rectangle is painted over [view] when it is on screen. */
    private fun isMasked(view: MixpanelSessionReplayView): Boolean =
        harness.capture { context -> screen(context, view) }.maskFrames.isNotEmpty()

    private fun screen(context: Context, view: View): View = FrameLayout(context).apply {
        (view.parent as? FrameLayout)?.removeView(view)
        addView(view, at(16, 24, 240, 22))
    }

    /** What the SDK does to the view sets on re-initialize, followed by the bridge's re-apply. */
    private fun reinitialize(autoMasked: Set<AutoMaskedView>) {
        SensitiveViewManager.deinitialize()
        SensitiveViewManager.autoMaskedViews = autoMasked
        SensitivityDeclarationRegistry.reapplyAll()
    }

    // ---- Cases -----------------------------------------------------------------------------

    /** Baseline: with Text auto-masked and no prop, the text is masked. */
    @Test
    fun noProp_autoMasks() {
        SensitiveViewManager.autoMaskedViews = setOf(AutoMaskedView.Text)
        val view = wrapper(paparazzi.context)

        assertTrue(isMasked(view))
    }

    /** The reported bug: `false` on a new view was skipped, so auto masking still applied. */
    @Test
    fun false_onFirstMount_unmasksAutoMaskedText() {
        SensitiveViewManager.autoMaskedViews = setOf(AutoMaskedView.Text)
        val view = wrapper(paparazzi.context)

        manager.setSensitive(view, false)

        assertFalse(isMasked(view))
    }

    /** `true` before any instance exists still masks, with automatic masking off. */
    @Test
    fun true_beforeInitialize_masks() {
        val view = wrapper(paparazzi.context)

        manager.setSensitive(view, true)

        assertTrue(isMasked(view))
    }

    /** Flipping at runtime takes effect both ways (explicit sensitive used to win over safe). */
    @Test
    fun flip_trueToFalse_unmasks_andBack() {
        SensitiveViewManager.autoMaskedViews = setOf(AutoMaskedView.Text)
        val view = wrapper(paparazzi.context)

        manager.setSensitive(view, true)
        manager.setSensitive(view, false)
        assertFalse(isMasked(view))

        manager.setSensitive(view, true)
        assertTrue(isMasked(view))
    }

    /** A removed prop (null) after `false` falls back to auto masking instead of staying safe. */
    @Test
    fun removedProp_afterFalse_fallsBackToAutoMasking() {
        SensitiveViewManager.autoMaskedViews = setOf(AutoMaskedView.Text)
        val view = wrapper(paparazzi.context)

        manager.setSensitive(view, false)
        manager.setSensitive(view, null)

        assertTrue(isMasked(view))
    }

    /** A removed prop after `true` leaves the sensitive set: nothing masks it with auto off. */
    @Test
    fun removedProp_afterTrue_clearsExplicitMask() {
        val view = wrapper(paparazzi.context)

        manager.setSensitive(view, true)
        manager.setSensitive(view, null)

        assertFalse(isMasked(view))
    }

    /** Re-initialize clears the SDK's sets; the bridge re-applies mounted views' props. */
    @Test
    fun reinitialize_reappliesMountedViews() {
        val safe = wrapper(paparazzi.context)
        val sensitive = wrapper(paparazzi.context)
        manager.setSensitive(safe, false)
        manager.setSensitive(sensitive, true)

        reinitialize(autoMasked = setOf(AutoMaskedView.Text))

        assertFalse(isMasked(safe))
        assertTrue(isMasked(sensitive))
    }

    /** A dropped view leaves the SDK's sets and the registry, and re-initialize doesn't re-add it. */
    @Test
    fun droppedView_isReleased_andNotRestoredOnReinitialize() {
        val view = wrapper(paparazzi.context)
        manager.setSensitive(view, true)

        manager.onDropViewInstance(view)
        assertEquals(0, SensitivityDeclarationRegistry.size())
        assertFalse(isMasked(view))

        reinitialize(autoMasked = emptySet())
        assertFalse(isMasked(view))
    }
}
