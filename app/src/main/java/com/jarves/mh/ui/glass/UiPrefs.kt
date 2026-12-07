package com.jarves.mh.ui.glass

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Global, observable UI switches (glass, blur, reduced motion). Call [init] once from MainActivity. */
object UiPrefs {
    private var prefs: SharedPreferences? = null
    private val _reduceAnimation = MutableStateFlow(false)
    private val _glassEffects = MutableStateFlow(true)
    private val _glassBlur = MutableStateFlow(true)
    private val _minimalUi = MutableStateFlow(false)

    val reduceAnimation: StateFlow<Boolean> get() = _reduceAnimation
    val glassEffects: StateFlow<Boolean> get() = _glassEffects
    val glassBlur: StateFlow<Boolean> get() = _glassBlur
    val minimalUi: StateFlow<Boolean> get() = _minimalUi

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("pocket_ui_prefs", Context.MODE_PRIVATE)
        prefs = p
        _reduceAnimation.value = p.getBoolean("reduce_animation", false)
        _glassEffects.value = p.getBoolean("glass_effects", true)
        _glassBlur.value = p.getBoolean("glass_blur", true)
        _minimalUi.value = p.getBoolean("minimal_ui", false)
    }

    fun setReduceAnimation(value: Boolean) = put("reduce_animation", value, _reduceAnimation)
    fun setGlassEffects(value: Boolean) = put("glass_effects", value, _glassEffects)
    fun setGlassBlur(value: Boolean) = put("glass_blur", value, _glassBlur)
    fun setMinimalUi(value: Boolean) = put("minimal_ui", value, _minimalUi)

    private fun put(key: String, value: Boolean, flow: MutableStateFlow<Boolean>) {
        flow.value = value
        prefs?.edit()?.putBoolean(key, value)?.apply()
    }
}
