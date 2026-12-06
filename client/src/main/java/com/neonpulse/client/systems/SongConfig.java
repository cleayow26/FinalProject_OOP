package com.neonpulse.client.systems;

public class SongConfig {

    private final String id;
    private final String title;
    private final String subtitle;
    private final String musicKey;
    private final float bpm;
    private final int beatsPerBar;
    private final float bar1OffsetSeconds;
    private final float startBar;
    private final float endBar;
    private final float pixelsPerBeat;
    private final float jumpDurationBeats;

    public SongConfig(
            String id,
            String title,
            String subtitle,
            String musicKey,
            float bpm,
            int beatsPerBar,
            float bar1OffsetSeconds,
            float startBar,
            float endBar,
            float pixelsPerBeat,
            float jumpDurationBeats
    ) {
        if (bpm <= 0f || beatsPerBar <= 0 || pixelsPerBeat <= 0f || jumpDurationBeats <= 0f) {
            throw new IllegalArgumentException("BPM, beatsPerBar, pixelsPerBeat, and jumpDurationBeats must be > 0");
        }
        if (endBar <= startBar) {
            throw new IllegalArgumentException("endBar must be greater than startBar");
        }
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.musicKey = musicKey;
        this.bpm = bpm;
        this.beatsPerBar = beatsPerBar;
        this.bar1OffsetSeconds = bar1OffsetSeconds;
        this.startBar = startBar;
        this.endBar = endBar;
        this.pixelsPerBeat = pixelsPerBeat;
        this.jumpDurationBeats = jumpDurationBeats;
    }

    public static SongConfig stage1() {
        return new SongConfig(
                "stage-1",
                "STAGE 1",
                "120 BPM",
                "bgm_stage1",
                120f,
                4,
                0.0f,
                1.0f,
                65.0f,
                240f,
                2.0f
        );
    }

    public static SongConfig stage2() {
        return new SongConfig(
                "stage-2",
                "STAGE 2",
                "96 BPM (I made it Double time)",
                "bgm_stage2",
                192f,
                4,
                0.0f,
                1.0f,
                130.0f,
                240f,
                2.0f
        );
    }

    public static SongConfig stage3() {
        return new SongConfig(
                "stage-3",
                "STAGE 3",
                "156 BPM",
                "bgm_stage3",
                156f,
                4,
                0.0f,
                1.0f,
                92.0f,
                240f,
                2.0f
        );
    }

    public float barToBeat(float bar) {
        return (bar - 1f) * beatsPerBar;
    }

    public float beatToBar(float beat) {
        return 1f + (beat / beatsPerBar);
    }

    public float barBeatToBeat(int bar, float beatInBar) {
        return (bar - 1) * beatsPerBar + (beatInBar - 1f);
    }

    public int beatToBarNumber(float beat) {
        return (int) Math.floor(beat / beatsPerBar) + 1;
    }

    public float beatToBeatInBar(float beat) {
        float mod = beat % beatsPerBar;
        if (mod < 0f) {
            mod += beatsPerBar;
        }
        return mod + 1f;
    }

    public float getSecondsPerBeat() {
        return 60f / bpm;
    }

    public float getJumpDurationSeconds() {
        return jumpDurationBeats * getSecondsPerBeat();
    }

    public float songTimeToBeat(float songTimeSeconds) {
        return (songTimeSeconds - bar1OffsetSeconds) / getSecondsPerBeat();
    }

    public float beatToSongTime(float beat) {
        return bar1OffsetSeconds + beat * getSecondsPerBeat();
    }

    public float getStartBeat() {
        return barToBeat(startBar);
    }

    public float getEndBeat() {
        return barToBeat(endBar);
    }

    public float getStartTimeSeconds() {
        return beatToSongTime(getStartBeat());
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public String getMusicKey() { return musicKey; }
    public float getBpm() { return bpm; }
    public int getBeatsPerBar() { return beatsPerBar; }
    public float getBar1OffsetSeconds() { return bar1OffsetSeconds; }
    public float getStartBar() { return startBar; }
    public float getEndBar() { return endBar; }
    public float getPixelsPerBeat() { return pixelsPerBeat; }
    public float getJumpDurationBeats() { return jumpDurationBeats; }
}