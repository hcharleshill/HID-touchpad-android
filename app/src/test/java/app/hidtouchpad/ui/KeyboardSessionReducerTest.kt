package app.hidtouchpad.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardSessionReducerTest {
    @Test
    fun barLabelFollowsImeVisibilityNotTheShowRequest() {
        val requested = KeyboardSessionReducer.reduce(
            KeyboardSession(),
            KeyboardEvent.ShowRequested,
        )
        assertTrue(requested.fieldVisible)
        assertFalse(requested.barShowsHide)

        val shown = KeyboardSessionReducer.reduce(
            requested,
            KeyboardEvent.ImeVisibility(true),
        )
        assertTrue(shown.barShowsHide)
        assertFalse(shown.tabBarVisible)
    }

    @Test
    fun hideRequestDoesNotClaimKeyboardClosedUntilImeHides() {
        val shown = KeyboardSession(imeVisible = true, fieldVisible = true)
        val hiding = KeyboardSessionReducer.reduce(shown, KeyboardEvent.HideRequested)
        assertTrue(hiding.barShowsHide)
        assertTrue(hiding.fieldVisible)
        assertTrue(hiding.awaitingHide)

        val hidden = KeyboardSessionReducer.reduce(hiding, KeyboardEvent.ImeVisibility(false))
        assertFalse(hidden.barShowsHide)
        assertFalse(hidden.fieldVisible)
        assertTrue(hidden.tabBarVisible)
    }

    @Test
    fun externalDismissRestoresKeyboardBarAndClearsField() {
        val shown = KeyboardSession(imeVisible = true, fieldVisible = true)
        val dismissed = KeyboardSessionReducer.reduce(shown, KeyboardEvent.ImeVisibility(false))
        assertFalse(dismissed.imeVisible)
        assertFalse(dismissed.fieldVisible)
        assertFalse(dismissed.barShowsHide)
        assertTrue(dismissed.tabBarVisible)
    }

    @Test
    fun keyboardTapAfterExternalDismissRequestsShowAgain() {
        val dismissed = KeyboardSessionReducer.reduce(
            KeyboardSession(imeVisible = true, fieldVisible = true),
            KeyboardEvent.ImeVisibility(false),
        )
        val reopen = KeyboardSessionReducer.reduce(dismissed, KeyboardEvent.ShowRequested)
        assertTrue(reopen.fieldVisible)
        assertTrue(reopen.awaitingShow)
        assertFalse(reopen.barShowsHide)
    }

    @Test
    fun imeHiddenWhileStillShowingKeepsTheField() {
        val showing = KeyboardSessionReducer.reduce(
            KeyboardSession(),
            KeyboardEvent.ShowRequested,
        )
        val stillWaiting = KeyboardSessionReducer.reduce(
            showing,
            KeyboardEvent.ImeVisibility(false),
        )
        assertTrue(stillWaiting.fieldVisible)
        assertTrue(stillWaiting.awaitingShow)
    }
}
