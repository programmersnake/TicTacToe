package com.dkostin.tictactoe.audio;

import lombok.extern.slf4j.Slf4j;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure-Java procedural audio synthesizer using {@code javax.sound.sampled}.
 * Synthesizes crisp tactile chimes and UI cues in memory with zero external audio files.
 */
@Slf4j
public final class SoundSynthesizer {

    public enum SoundEffect {
        MOVE_X,
        MOVE_O,
        UNDO,
        HINT,
        INVALID,
        WIN,
        DRAW,
        BUTTON_CLICK
    }

    private static final float SAMPLE_RATE = 22_050f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 8, 1, true, false);
    private static final long MIN_RETRIGGER_MS = 40L;

    private static final SoundSynthesizer INSTANCE = new SoundSynthesizer();

    private final Map<SoundEffect, byte[]> pcmBank = new EnumMap<>(SoundEffect.class);
    private final Map<SoundEffect, Long> lastPlayedMs = new ConcurrentHashMap<>();
    private volatile boolean muted = false;
    private final boolean audioSupported;

    private SoundSynthesizer() {
        synthesizeAll();
        boolean supported = false;
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
            supported = AudioSystem.isLineSupported(info);
        } catch (Exception e) {
            log.debug("Audio output unavailable in this environment", e);
        }
        this.audioSupported = supported;
    }

    public static SoundSynthesizer getInstance() {
        return INSTANCE;
    }

    public boolean toggleMute() {
        this.muted = !this.muted;
        return this.muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isMuted() {
        return muted;
    }

    public byte[] getPcmBuffer(SoundEffect effect) {
        byte[] buf = pcmBank.get(effect);
        return buf != null ? buf.clone() : new byte[0];
    }

    public void play(SoundEffect effect) {
        if (muted || !audioSupported || effect == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Long prev = lastPlayedMs.get(effect);
        if (prev != null && (now - prev) < MIN_RETRIGGER_MS) {
            return;
        }
        lastPlayedMs.put(effect, now);

        byte[] pcm = pcmBank.get(effect);
        if (pcm == null || pcm.length == 0) {
            return;
        }

        Thread.ofVirtual().start(() -> {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
            try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                line.open(FORMAT, Math.max(2048, pcm.length));
                line.start();
                line.write(pcm, 0, pcm.length);
                line.drain();
            } catch (Exception ignored) {
                // Ignore audio line contention or headless sandbox audio restrictions
            }
        });
    }

    private void synthesizeAll() {
        pcmBank.put(SoundEffect.MOVE_X, synthPitchSweep(520, 820, 65, 0.30, 0.30));
        pcmBank.put(SoundEffect.MOVE_O, synthPitchSweep(660, 440, 75, 0.45, 0.30));
        pcmBank.put(SoundEffect.UNDO, synthMelody(
            new double[]{587.33, 440.00},
            new int[]{45, 65}, 0.35, 0.28
        ));
        pcmBank.put(SoundEffect.HINT, synthMelody(
            new double[]{783.99, 987.77, 1174.66},
            new int[]{45, 45, 80}, 0.25, 0.28
        ));
        pcmBank.put(SoundEffect.INVALID, synthPitchSweep(220, 140, 90, 0.50, 0.32));
        pcmBank.put(SoundEffect.WIN, synthMelody(
            new double[]{523.25, 659.25, 783.99, 1046.50},
            new int[]{70, 70, 85, 200}, 0.40, 0.36
        ));
        pcmBank.put(SoundEffect.DRAW, synthMelody(
            new double[]{440.00, 415.30, 392.00},
            new int[]{80, 80, 160}, 0.50, 0.30
        ));
        pcmBank.put(SoundEffect.BUTTON_CLICK, synthNote(880, 32, 0.25, 0.22));
    }

    private static byte[] synthPitchSweep(
            double startHz, double endHz, int durationMs, double dutyCycle, double volume) {
        int samples = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] out = new byte[samples];
        double phase = 0.0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double freq = startHz + (endHz - startHz) * t;
            phase = (phase + freq / SAMPLE_RATE) % 1.0;
            double env = 1.0 - 0.75 * t;
            double wave = (phase < dutyCycle) ? 1.0 : -1.0;
            out[i] = (byte) Math.clamp(Math.round(wave * env * volume * 120.0), -127, 127);
        }
        return out;
    }

    private static byte[] synthNote(
            double freqHz, int durationMs, double dutyCycle, double volume) {
        int samples = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] out = new byte[samples];
        double phase = 0.0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            phase = (phase + freqHz / SAMPLE_RATE) % 1.0;
            double env = Math.min(1.0, (1.0 - t) * 3.5);
            double wave = (phase < dutyCycle) ? 1.0 : -1.0;
            out[i] = (byte) Math.clamp(Math.round(wave * env * volume * 120.0), -127, 127);
        }
        return out;
    }

    private static byte[] synthMelody(
            double[] freqs, int[] durationsMs, double dutyCycle, double volume) {
        byte[][] parts = new byte[freqs.length][];
        for (int i = 0; i < freqs.length; i++) {
            parts[i] = synthNote(freqs[i], durationsMs[i], dutyCycle, volume);
        }
        return concat(parts);
    }

    private static byte[] concat(byte[]... chunks) {
        int total = 0;
        for (byte[] c : chunks) {
            total += c.length;
        }
        byte[] result = new byte[total];
        int pos = 0;
        for (byte[] c : chunks) {
            System.arraycopy(c, 0, result, pos, c.length);
            pos += c.length;
        }
        return result;
    }
}
