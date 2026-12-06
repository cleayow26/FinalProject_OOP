package com.neonpulse.client.level;

import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.Obstacle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable chart data for one stage.
 *
 * <p>Every cue, spike and platform start is quantized to a whole beat. A jump
 * cue sits on a beat and its spike sits exactly one beat later, at the apex of
 * the two-beat jump. This keeps the chart free of syncopated spike placement.</p>
 */
public final class LevelData {

    public static final float GROUND_Y = 90f;
    public static final float LEVEL_LENGTH = 5000f;
    public static final float PLAYER_X = 150f;
    public static final float PLAYER_SIZE = 40f;
    public static final float JUMP_HEIGHT = 130f;

    public static final float PLATFORM_HEIGHT = 15f;
    public static final float SPIKE_WIDTH = 35f;
    public static final float SPIKE_HEIGHT = 55f;

    private static final float SPIKE_INSET_X = 10f;
    private static final float SPIKE_INSET_TOP = 10f;
    private static final float BEAT_EPSILON = 0.0001f;

    private final SongConfig config;
    private final List<Obstacle> platforms;
    private final List<Obstacle> spikes;
    private final List<Rectangle> spikeVisuals;
    private final List<BeatCue> beatCues;

    private LevelData(
            SongConfig config,
            List<Obstacle> platforms,
            List<Obstacle> spikes,
            List<Rectangle> spikeVisuals,
            List<BeatCue> beatCues
    ) {
        this.config = config;
        this.platforms = Collections.unmodifiableList(platforms);
        this.spikes = Collections.unmodifiableList(spikes);
        this.spikeVisuals = Collections.unmodifiableList(spikeVisuals);
        this.beatCues = Collections.unmodifiableList(beatCues);
    }

    public float beatToWorldX(float beat) {
        return PLAYER_X + PLAYER_SIZE / 2f + beat * config.getPixelsPerBeat();
    }

    public float surfaceBelow(float left, float width, float fromY) {
        float surface = GROUND_Y;
        for (Obstacle platform : platforms) {
            Rectangle box = platform.getHitbox();
            float top = box.y + box.height;
            boolean overlaps = left + width > box.x && left < box.x + box.width;
            if (overlaps && top <= fromY + 0.5f && top > surface) {
                surface = top;
            }
        }
        return surface;
    }

    public boolean touchesSpike(Rectangle playerHitbox) {
        for (Obstacle spike : spikes) {
            if (spike.collidesWith(playerHitbox)) {
                return true;
            }
        }
        return false;
    }

    public void resetCues() {
        for (BeatCue cue : beatCues) {
            cue.reset();
        }
    }

    public SongConfig getConfig() { return config; }
    public List<Obstacle> getPlatforms() { return platforms; }
    public List<Obstacle> getSpikes() { return spikes; }
    public List<Rectangle> getSpikeVisuals() { return spikeVisuals; }
    public List<BeatCue> getBeatCues() { return beatCues; }

    /**
     * Builds a chart from three whole-bar sections:
     * <ul>
     *   <li>double jump bar (cues on beats 1 and 3),</li>
     *   <li>platform bar (ground jump, then a platform jump over a spike),</li>
     *   <li>single jump bar (cue on beat 2).</li>
     * </ul>
     *
     * <p>The sequence repeats until the song's last playable bar. Every
     * generated value is a whole beat, so no section can introduce a
     * fractional/syncopated cue.</p>
     */
    public static LevelData createStageLevel(SongConfig config) {
        Builder builder = new Builder(config);
        int start = (int) Math.ceil(config.getStartBar());
        int lastPlayableBar = (int) Math.floor(config.getEndBar()) - 1;

        int bar = start + 1;
        int section = 0;
        while (bar <= lastPlayableBar) {
            switch (section % 3) {
                case 0 -> {
                    builder.addDoubleJumpBar(bar);
                    bar++;
                }
                case 1 -> {
                    if (bar + 1 <= lastPlayableBar) {
                        builder.addPlatformBar(bar);
                        bar += 2;
                    } else {
                        builder.addDoubleJumpBar(bar);
                        bar++;
                    }
                }
                default -> {
                    builder.addSingleJumpBar(bar);
                    bar++;
                }
            }
            section++;
        }

        return builder.build();
    }

    public static class Builder {

        private final SongConfig config;
        private final List<Obstacle> platforms = new ArrayList<>();
        private final List<Obstacle> spikes = new ArrayList<>();
        private final List<Rectangle> spikeVisuals = new ArrayList<>();
        private final List<BeatCue> beatCues = new ArrayList<>();

        public Builder(SongConfig config) {
            this.config = config;
        }

        private float beatToWorldX(float beat) {
            return PLAYER_X + PLAYER_SIZE / 2f + beat * config.getPixelsPerBeat();
        }

        /** One cue on beat 1 and one on beat 3. Spikes sit one beat later. */
        public Builder addDoubleJumpBar(int bar) {
            addJump(bar, 1);
            addJump(bar, 3);
            return this;
        }

        /** One cue on beat 2, giving the chart a short breath. */
        public Builder addSingleJumpBar(int bar) {
            addJump(bar, 2);
            return this;
        }

        /**
         * Ground jump onto a platform, then a platform jump over a spike.
         * The platform lasts five beats so the landing and take-off stay on
         * whole beats.
         */
        public Builder addPlatformBar(int bar) {
            float platformStart = config.barBeatToBeat(bar, 1);
            addBeatCue(platformStart, GROUND_Y);
            addPlatform(platformStart, 5f, 90f);

            float platformTop = GROUND_Y + 90f + PLATFORM_HEIGHT;
            float takeOffBeat = config.barBeatToBeat(bar, 4);
            addBeatCue(takeOffBeat, platformTop);
            addSpikeAtBeat(
                    takeOffBeat + config.getJumpDurationBeats() / 2f,
                    platformTop
            );
            return this;
        }

        /**
         * A jump is charted on a whole beat. With a two-beat jump the spike
         * lands precisely on the next whole beat (the jump apex).
         */
        public Builder addJump(int bar, int beatInBar) {
            float cueBeat = config.barBeatToBeat(bar, beatInBar);
            addBeatCue(cueBeat, GROUND_Y);
            addSpikeAtBeat(
                    cueBeat + config.getJumpDurationBeats() / 2f,
                    GROUND_Y
            );
            return this;
        }

        public Builder addSpikeAt(int bar, float beatInBar, float baseY) {
            return addSpikeAtBeat(config.barBeatToBeat(bar, beatInBar), baseY);
        }

        public Builder addSpikeAtBeat(float centerBeat, float baseY) {
            requireWholeBeat(centerBeat);
            float visualX = beatToWorldX(centerBeat) - SPIKE_WIDTH / 2f;
            spikeVisuals.add(new Rectangle(visualX, baseY, SPIKE_WIDTH, SPIKE_HEIGHT));
            spikes.add(new Obstacle(
                    Obstacle.Type.SPIKE,
                    visualX + SPIKE_INSET_X,
                    baseY,
                    SPIKE_WIDTH - 2f * SPIKE_INSET_X,
                    SPIKE_HEIGHT - SPIKE_INSET_TOP
            ));
            return this;
        }

        public Builder addPlatformAt(
                int startBar,
                float startBeatInBar,
                float lengthBeats,
                float elevationAboveGround
        ) {
            return addPlatform(
                    config.barBeatToBeat(startBar, startBeatInBar),
                    lengthBeats,
                    elevationAboveGround
            );
        }

        public Builder addPlatform(
                float startBeat,
                float lengthBeats,
                float elevationAboveGround
        ) {
            requireWholeBeat(startBeat);
            if (lengthBeats <= 0f) {
                throw new IllegalArgumentException("Platform length must be positive");
            }
            float x = beatToWorldX(startBeat);
            float width = lengthBeats * config.getPixelsPerBeat();
            float y = GROUND_Y + elevationAboveGround;
            platforms.add(new Obstacle(Obstacle.Type.PLATFORM, x, y, width, PLATFORM_HEIGHT));
            return this;
        }

        public Builder addBeatCueAt(int bar, float beatInBar, float y) {
            return addBeatCue(config.barBeatToBeat(bar, beatInBar), y);
        }

        public Builder addBeatCue(float beat, float y) {
            requireWholeBeat(beat);
            beatCues.add(new BeatCue(
                    beat,
                    config.beatToBarNumber(beat),
                    config.beatToBeatInBar(beat),
                    beatToWorldX(beat),
                    y
            ));
            return this;
        }

        private void requireWholeBeat(float beat) {
            if (Math.abs(beat - Math.round(beat)) > BEAT_EPSILON) {
                throw new IllegalArgumentException(
                        "Chart is not quantized to a whole beat: " + beat
                );
            }
        }

        private void validateChart() {
            Set<Long> cueBeats = new HashSet<>();
            for (BeatCue cue : beatCues) {
                long key = Math.round(cue.getBeat());
                if (!cueBeats.add(key)) {
                    throw new IllegalStateException(
                            "Duplicate beat cue at beat " + key
                    );
                }
            }

            Set<Long> spikeBeats = new HashSet<>();
            for (Rectangle spike : spikeVisuals) {
                float centerX = spike.x + spike.width / 2f;
                float beat = (centerX - PLAYER_X - PLAYER_SIZE / 2f)
                        / config.getPixelsPerBeat();
                long key = Math.round(beat);
                if (!spikeBeats.add(key)) {
                    throw new IllegalStateException(
                            "Duplicate spike at beat " + key
                    );
                }
            }
        }

        public LevelData build() {
            validateChart();
            return new LevelData(config, platforms, spikes, spikeVisuals, beatCues);
        }
    }
}
