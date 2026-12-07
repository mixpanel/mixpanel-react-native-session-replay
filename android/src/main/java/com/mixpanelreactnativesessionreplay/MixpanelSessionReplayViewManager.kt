package com.mixpanelreactnativesessionreplay

import com.facebook.react.module.annotations.ReactModule
import com.facebook.react.uimanager.ViewGroupManager
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.annotations.ReactProp

@ReactModule(name = MixpanelSessionReplayViewManager.REACT_CLASS)
class MixpanelSessionReplayViewManager : ViewGroupManager<MixpanelSessionReplayView>() {

    companion object {
        const val REACT_CLASS = "MixpanelSessionReplayView"
    }

    override fun getName(): String {
        return REACT_CLASS
    }

    override fun createViewInstance(reactContext: ThemedReactContext): MixpanelSessionReplayView {
        return MixpanelSessionReplayView(reactContext)
    }

    // Boxed on purpose: React passes null when the prop is removed, which must clear the
    // flag. A primitive Boolean would receive false and mark the view safe instead.
    @ReactProp(name = "sensitive")
    fun setSensitive(view: MixpanelSessionReplayView, sensitive: Boolean?) {
        // log the sensitive property change
        println("MixpanelSessionReplayView - setSensitive called with value: $sensitive for view: $view")
        view.setSensitive(sensitive)
    }

    override fun onDropViewInstance(view: MixpanelSessionReplayView) {
        // The SDK holds registered views strongly, so remove the view before React lets go.
        view.release()
        super.onDropViewInstance(view)
    }

    @ReactProp(name = "wireframeText")
    fun setWireframeText(view: MixpanelSessionReplayView, wireframeText: String?) {
        view.setWireframeText(wireframeText)
    }
}
