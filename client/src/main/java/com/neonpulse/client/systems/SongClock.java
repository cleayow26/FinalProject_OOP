package com.neonpulse.client.systems;

import com.neonpulse.client.systems.AudioManager;

public class SongClock {

    private final SongConfig config;

    private float rawSongTimeSeconds = 0f;
    private float calibrationOffsetSeconds = 0f;
    private boolean running = false;
    private boolean finished = false;

    public SongClock(SongConfig config) {
        this.config = config;
    }

    public void start() {
        rawSongTimeSeconds = config.getStartTimeSeconds();
        running = true;
        finished = false;
        AudioManager.getInstance().playMusic(config.getMusicKey(), rawSongTimeSeconds);
    }

    public void update(float delta) {
        if (!running || finished) {
            return;
        }

        rawSongTimeSeconds += delta;

        float audioPos = AudioManager.getInstance().getMusicPosition();
        if (audioPos > 0f) {
            float drift = audioPos - rawSongTimeSeconds;
            if (Math.abs(drift) > 0.030f) {
                rawSongTimeSeconds = audioPos;
            } else {
                rawSongTimeSeconds += drift * Math.min(1f, delta * 12f);
            }
        }

        if (getCurrentBeat() >= config.getEndBeat()) {
            finished = true;
            running = false;
        }
    }

    public void pause() {
        if (running) {
            running = false;
            AudioManager.getInstance().pauseMusic();
        }
    }

    public void resume() {
        if (!running && !finished) {
            running = true;
            AudioManager.getInstance().resumeMusic();
        }
    }

    public void stop() {
        running = false;
        AudioManager.getInstance().stopMusic();
    }

    public void adjustCalibrationMs(float deltaMs) {
        calibrationOffsetSeconds += deltaMs / 1000f;
    }

    public float getCalibrationMs() {
        return calibrationOffsetSeconds * 1000f;
    }

    public float getEffectiveSongTime() {
        return rawSongTimeSeconds + calibrationOffsetSeconds;
    }

    public float getCurrentBeat() {
        return config.songTimeToBeat(getEffectiveSongTime());
    }

    public float getBeatProgress() {
        float beat = getCurrentBeat();
        float frac = beat - (float) Math.floor(beat);
        return frac < 0f ? frac + 1f : frac;
    }

    public float getBeatPulse() {
        float remaining = Math.max(0f, 1f - getBeatProgress());
        return remaining * remaining * remaining;
    }

    public float getProgress() {
        float startBeat = config.getStartBeat();
        float endBeat = config.getEndBeat();
        float span = endBeat - startBeat;
        if (span <= 0f) {
            return 1f;
        }
        float progress = (getCurrentBeat() - startBeat) / span;
        return Math.max(0f, Math.min(1f, progress));
    }

    public SongConfig getConfig() { return config; }
    public boolean isRunning() { return running; }
    public boolean isFinished() { return finished; }
}