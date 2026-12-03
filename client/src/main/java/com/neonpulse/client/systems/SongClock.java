package com.neonpulse.client.systems;

public class SongClock {

    private static final float HARD_SNAP_THRESHOLD_SEC = 0.10f;
    private static final float DRIFT_DEADZONE_SEC = 0.004f;
    private static final float DRIFT_CORRECTION_FACTOR = 0.20f;

    private final AudioManager audioManager;
    private final SongConfig config;

    private boolean audioBacked;
    private boolean playing;
    private boolean paused;
    private boolean awaitingSeekSync;

    private float songTimeSeconds;
    private float lastReportedAudioPos;
    private float lastDriftMs;
    private float calibrationOffsetSeconds = 0f;

    public SongClock(SongConfig config) {
        this(AudioManager.getInstance(), config);
    }

    public SongClock(AudioManager audioManager, SongConfig config) {
        this.audioManager = audioManager;
        this.config = config;
        resetState();
    }

    public void start() {
        resetState();
        playing = true;
        paused = false;
        audioBacked = audioManager.hasMusic(config.getMusicKey());
        if (audioBacked) {
            audioManager.playMusic(config.getMusicKey(), config.getStartTimeSeconds());
        }
    }

    public void pause() {
        if (!playing || paused) {
            return;
        }
        paused = true;
        if (audioBacked) {
            audioManager.pauseMusic();
        }
    }

    public void resume() {
        if (!playing || !paused) {
            return;
        }
        paused = false;
        if (audioBacked) {
            audioManager.resumeMusic();
            float reported = audioManager.getMusicPosition();
            if (reported >= 0f && (!awaitingSeekSync || reported >= config.getStartTimeSeconds() - 0.1f)) {
                songTimeSeconds = reported;
                lastReportedAudioPos = reported;
            }
        }
    }

    public void stop() {
        playing = false;
        paused = false;
        if (audioBacked) {
            audioManager.stopMusic();
        }
    }

    private void resetState() {
        songTimeSeconds = config.getStartTimeSeconds();
        lastReportedAudioPos = -1f;
        lastDriftMs = 0f;
        awaitingSeekSync = config.getStartTimeSeconds() > 0.05f;
    }

    public void update(float delta) {
        if (!playing || paused) {
            return;
        }

        songTimeSeconds += delta;

        if (!audioBacked || !audioManager.isMusicPlaying()) {
            return;
        }

        float reported = audioManager.getMusicPosition();
        if (reported < 0f) {
            return;
        }

        if (awaitingSeekSync) {
            if (reported >= config.getStartTimeSeconds() - 0.1f) {
                awaitingSeekSync = false;
                lastReportedAudioPos = reported;
            }
            return;
        }

        if (lastReportedAudioPos >= 0f && reported < lastReportedAudioPos - 0.5f) {
            return;
        }

        if (lastReportedAudioPos < 0f || Math.abs(reported - lastReportedAudioPos) > 0.0005f) {
            lastReportedAudioPos = reported;
            float drift = reported - songTimeSeconds;
            lastDriftMs = drift * 1000f;

            if (Math.abs(drift) > HARD_SNAP_THRESHOLD_SEC) {
                songTimeSeconds = reported;
            } else if (Math.abs(drift) > DRIFT_DEADZONE_SEC) {
                songTimeSeconds += drift * DRIFT_CORRECTION_FACTOR;
            }
        }
    }

    public float getSongTimeSeconds() {
        return songTimeSeconds;
    }

    public float getEffectiveSongTime() {
        return songTimeSeconds - calibrationOffsetSeconds;
    }

    public float getCurrentBeat() {
        return config.songTimeToBeat(getEffectiveSongTime());
    }

    public float getBeatProgress() {
        float beat = getCurrentBeat();
        return beat - (float) Math.floor(beat);
    }

    public float getBeatPulse() {
        float inv = 1f - getBeatProgress();
        return inv * inv * inv;
    }

    public float getProgress() {
        float span = config.getEndBeat() - config.getStartBeat();
        if (span <= 0f) {
            return 1f;
        }
        float raw = (getCurrentBeat() - config.getStartBeat()) / span;
        return Math.max(0f, Math.min(1f, raw));
    }

    public boolean isFinished() {
        return getCurrentBeat() >= config.getEndBeat();
    }

    public void adjustCalibrationMs(float deltaMs) {
        calibrationOffsetSeconds += deltaMs / 1000f;
    }

    public float getCalibrationMs() {
        return calibrationOffsetSeconds * 1000f;
    }

    public float getLastDriftMs() {
        return lastDriftMs;
    }

    public boolean isAudioBacked() {
        return audioBacked;
    }

    public SongConfig getConfig() {
        return config;
    }
}