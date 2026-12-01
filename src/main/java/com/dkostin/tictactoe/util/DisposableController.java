package com.dkostin.tictactoe.util;

/**
 * Lifecycle hook for JavaFX controllers that hold background tasks or timers
 * requiring deterministic cleanup before scene transitions or window close.
 */
public interface DisposableController {

    void dispose();
}
