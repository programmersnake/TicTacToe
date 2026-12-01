package com.dkostin.tictactoe.config;

import com.dkostin.tictactoe.config.UserPreferencesStore.UserPreferences;
import com.dkostin.tictactoe.model.Difficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class UserPreferencesStoreTest {

    @Test
    void loadsDefaultsSavesCustomPreferencesAndFormatsSummary(@TempDir Path tempDir) {
        Path prefsPath = tempDir.resolve("prefs.properties");
        UserPreferencesStore store = new UserPreferencesStore(prefsPath);

        UserPreferences defaults = store.load();
        assertEquals(3, defaults.boardSize());
        assertEquals(3, defaults.winLength());
        assertEquals(Difficulty.MEDIUM, defaults.difficulty());
        assertTrue(defaults.humanPlaysFirst());
        assertEquals("3x3 (3 in a row)  •  AI: Medium  •  Play as X", defaults.summaryLine());

        UserPreferences custom = new UserPreferences(
            "Denis",
            "Elena",
            Difficulty.UNBEATABLE,
            6,
            4,
            false,
            true
        );
        store.save(custom);

        UserPreferences reloaded = store.load();
        assertEquals("Denis", reloaded.player1Name());
        assertEquals("Elena", reloaded.player2Name());
        assertEquals(Difficulty.UNBEATABLE, reloaded.difficulty());
        assertEquals(6, reloaded.boardSize());
        assertEquals(4, reloaded.winLength());
        assertFalse(reloaded.humanPlaysFirst());
        assertTrue(reloaded.muted());
        assertEquals("6x6 (4 in a row)  •  AI: Unbeatable  •  Play as O", reloaded.summaryLine());
    }
}
