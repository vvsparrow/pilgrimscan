package com.pilgrimscan.feat.ui.model

sealed interface ScannerUiEffect {
    data class TriggerHapticFeedback(
        val success: Boolean,
    ) : ScannerUiEffect

    data class ShowToast(
        val message: String,
    ) : ScannerUiEffect
}
