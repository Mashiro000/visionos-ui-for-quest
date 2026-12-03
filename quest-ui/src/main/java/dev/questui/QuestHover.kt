package dev.questui

import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

internal fun Modifier.trackQuestHover(enabled: Boolean, position: MutableState<Offset?>): Modifier =
    pointerInput(enabled, position) {
        if (!enabled) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                when (event.type) {
                    PointerEventType.Enter, PointerEventType.Move ->
                        position.value = event.changes.firstOrNull { !it.pressed && !it.previousPressed }?.position
                    PointerEventType.Exit -> position.value = null
                }
            }
        }
    }
