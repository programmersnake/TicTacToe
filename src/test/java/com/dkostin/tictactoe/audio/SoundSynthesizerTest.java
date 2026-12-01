package com.dkostin.tictactoe.audio;

import com.dkostin.tictactoe.audio.SoundSynthesizer.SoundEffect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SoundSynthesizerTest {

    @Test
    void synthesizesNonEmptyPcmForEverySoundEffectAndTogglesMute() {
        SoundSynthesizer synth = SoundSynthesizer.getInstance();
        for (SoundEffect effect : SoundEffect.values()) {
            byte[] pcm = synth.getPcmBuffer(effect);
            assertTrue(pcm.length > 0, "Expected non-empty PCM buffer for " + effect);
        }

        boolean initial = synth.isMuted();
        try {
            assertEquals(!initial, synth.toggleMute());
            assertEquals(initial, synth.toggleMute());
        } finally {
            synth.setMuted(initial);
        }
    }
}
