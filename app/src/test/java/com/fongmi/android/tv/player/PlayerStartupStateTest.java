package com.fongmi.android.tv.player;

import static org.junit.Assert.assertEquals;

import androidx.media3.common.Player;

import org.junit.Test;

public class PlayerStartupStateTest {

    @Test
    public void startupTimeoutStaysActiveWhilePreparingOrBuffering() {
        assertEquals(true, PlayerStartupState.shouldKeepTimeout(Player.STATE_IDLE));
        assertEquals(true, PlayerStartupState.shouldKeepTimeout(Player.STATE_BUFFERING));
    }

    @Test
    public void startupTimeoutClearsOnlyAfterReadyOrTerminalState() {
        assertEquals(false, PlayerStartupState.shouldKeepTimeout(Player.STATE_READY));
        assertEquals(false, PlayerStartupState.shouldKeepTimeout(Player.STATE_ENDED));
    }
}
