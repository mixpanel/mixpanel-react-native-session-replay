package com.mixpanelreactnativesessionreplay

import android.content.Context
import com.facebook.react.views.view.ReactViewGroup
import com.mixpanel.android.sessionreplay.MPSessionReplay
import com.mixpanel.android.sessionreplay.extensions.mpReplaySensitive
import com.mixpanel.android.sessionreplay.extensions.mpWireframeText
import com.mixpanel.android.sessionreplay.sensitive_views.SensitiveViewManager
import java.util.Collections
import java.util.WeakHashMap

internal class WireframeTextDeclaration(
    private val applyText: (String?) -> Unit,
) {
    private var text: String? = null

    init {
        WireframeTextDeclarationRegistry.register(this)
    }

    fun update(text: String?) {
        if (this.text == text) return

        this.text = text
        applyText(text)
    }

    fun reapply() {
        // A null value means the declaration is already absent from the freshly reset SDK registry.
        text?.let(applyText)
    }
}

internal object WireframeTextDeclarationRegistry {
    private val declarations =
        Collections.synchronizedMap(WeakHashMap<WireframeTextDeclaration, Unit>())

    fun register(declaration: WireframeTextDeclaration) {
        declarations[declaration] = Unit
    }

    fun reapplyAll() {
        val snapshot = synchronized(declarations) { declarations.keys.toList() }
        snapshot.forEach(WireframeTextDeclaration::reapply)
    }

    internal fun clearForTests() {
        declarations.clear()
    }
}

/**
 * The `sensitive` prop of one view, applied to the SDK's view manager.
 *
 * Three states, matching iOS's `mpReplaySensitive: Bool?`:
 * - `true`: masked, whatever automatic masking says.
 * - `false`: safe. The view and its children are exempt from automatic masking.
 * - `null`: unset. Automatic masking decides, as if the prop were never passed.
 *
 * Starts unset rather than `false`, so the first value is always applied: a view that
 * mounts with `sensitive={false}` is registered as safe, not skipped. A prop removed from
 * the JSX arrives as `null` and returns the view to unset; it must not become `false`,
 * which would unmask the view's children.
 */
internal class SensitivityDeclaration(
    private val applySensitivity: (Boolean?) -> Unit,
) {
    private var sensitive: Boolean? = null

    init {
        SensitivityDeclarationRegistry.register(this)
    }

    fun update(sensitive: Boolean?) {
        if (this.sensitive == sensitive) return

        this.sensitive = sensitive
        applySensitivity(sensitive)
    }

    fun reapply() {
        // Null means there is nothing to restore: the SDK's sets were just cleared.
        sensitive?.let(applySensitivity)
    }

    /**
     * Called when the view is dropped. Removes it from the SDK's view sets, which hold
     * views strongly, and from the registry so a later re-initialize can't re-add it.
     */
    fun release() {
        SensitivityDeclarationRegistry.unregister(this)
        if (sensitive != null) {
            sensitive = null
            applySensitivity(null)
        }
    }
}

internal object SensitivityDeclarationRegistry {
    private val declarations =
        Collections.synchronizedMap(WeakHashMap<SensitivityDeclaration, Unit>())

    fun register(declaration: SensitivityDeclaration) {
        declarations[declaration] = Unit
    }

    fun unregister(declaration: SensitivityDeclaration) {
        declarations.remove(declaration)
    }

    fun reapplyAll() {
        val snapshot = synchronized(declarations) { declarations.keys.toList() }
        snapshot.forEach(SensitivityDeclaration::reapply)
    }

    internal fun size(): Int = declarations.size

    internal fun clearForTests() {
        declarations.clear()
    }
}

class MixpanelSessionReplayView(context: Context) : ReactViewGroup(context) {
    private val sensitivityDeclaration = SensitivityDeclaration(::applySensitivity)
    private val wireframeTextDeclaration = WireframeTextDeclaration(::mpWireframeText)

    /**
     * Marks this view as sensitive (masked) or safe (unmasked) in recordings.
     *
     * Like [setWireframeText], this needs no live [MPSessionReplay] instance: the
     * declaration is held by the SDK's view manager, so a prop that arrives before
     * `initialize` still applies.
     *
     * `null` (the prop was removed) clears the flag, so automatic masking applies again.
     */
    fun setSensitive(sensitive: Boolean?) {
        sensitivityDeclaration.update(sensitive)
    }

    /** Called by the view manager when React drops this view. */
    internal fun release() {
        sensitivityDeclaration.release()
    }

    /**
     * Declares the text recorded for this view in the `mp_wireframe` event.
     *
     * Orthogonal to [setSensitive] — this has no bearing on which pixels are captured,
     * and masking has no bearing on the declared text. Unlike sensitivity, it needs no
     * live [MPSessionReplay] instance: the declaration is held by the SDK's view manager,
     * so a prop that arrives before `initialize` still applies.
     */
    fun setWireframeText(text: String?) {
        wireframeTextDeclaration.update(text)
    }

    private fun applySensitivity(sensitive: Boolean?) {
        if (sensitive == null) {
            SensitiveViewManager.removeSensitiveView(this)
            SensitiveViewManager.removeSafeView(this)
        } else {
            // Adds the view to one set and removes it from the other, so flipping the prop
            // at runtime takes effect (otherwise explicit sensitive would win over safe).
            mpReplaySensitive(sensitive)
        }
    }
}
