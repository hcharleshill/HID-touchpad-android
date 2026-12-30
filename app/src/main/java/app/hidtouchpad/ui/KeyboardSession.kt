package app.hidtouchpad.ui

/**
 * Keyboard chrome follows the real IME, not a local toggle flag.
 * The text field can be composed while the IME is still animating in or out.
 */
data class KeyboardSession(
    val imeVisible: Boolean = false,
    val fieldVisible: Boolean = false,
    val awaitingShow: Boolean = false,
    val awaitingHide: Boolean = false,
) {
    val barShowsHide: Boolean get() = imeVisible
    val tabBarVisible: Boolean get() = !imeVisible
}

sealed interface KeyboardEvent {
    data object ShowRequested : KeyboardEvent
    data object HideRequested : KeyboardEvent
    data class ImeVisibility(val visible: Boolean) : KeyboardEvent
}

object KeyboardSessionReducer {
    fun reduce(state: KeyboardSession, event: KeyboardEvent): KeyboardSession = when (event) {
        KeyboardEvent.ShowRequested -> state.copy(
            fieldVisible = true,
            awaitingShow = true,
            awaitingHide = false,
        )
        KeyboardEvent.HideRequested -> state.copy(
            awaitingHide = true,
            awaitingShow = false,
        )
        is KeyboardEvent.ImeVisibility -> if (event.visible) {
            state.copy(
                imeVisible = true,
                fieldVisible = true,
                awaitingShow = false,
                awaitingHide = false,
            )
        } else {
            val keepField = state.awaitingShow
            state.copy(
                imeVisible = false,
                fieldVisible = keepField,
                awaitingShow = keepField,
                awaitingHide = false,
            )
        }
    }
}
