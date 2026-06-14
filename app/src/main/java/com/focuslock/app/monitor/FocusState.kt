package com.focuslock.app.monitor

// After the user passes the Focus exit gate during a scheduled window,
// Focus must not immediately re-activate. We suppress re-activation until
// this timestamp (normally the end of the current Focus window).
object FocusState {
    @Volatile
    var suppressUntilMillis: Long = 0L
}
