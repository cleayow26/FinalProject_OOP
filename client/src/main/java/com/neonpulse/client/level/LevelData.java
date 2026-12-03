package com.neonpulse.client.level;

import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.Obstacle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LevelData {

    public static final float GROUND_Y = 90f;
    public static final float PLAYER_X = 150f;
    public static final float PLAYER_SIZE = 40f;

    public static final float PLATFORM_HEIGHT = 15f;
    public static final float SPIKE_WIDTH = 35f;
    public static final float SPIKE_HEIGHT = 55f;

    private static final float SPIKE_INSET_X = 10f;
    private static final float SPIKE_INSET_TOP = 10f;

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

    public static LevelData createStageLevel(SongConfig config) {
        Builder b = new Builder(config);
        int start = (int) Math.ceil(config.getStartBar());
        int lastPlayableBar = (int) Math.floor(config.getEndBar()) - 1;

        int bar = start + 1;
        while (bar <= lastPlayableBar) {
            int phrase = ((bar - (start + 1)) / 4) % 3;

            if (phrase == 0) {
                b.addSpikeForJumpAt(bar, 1f);
                b.addSpikeForJumpAt(bar, 3f);
            } else if (phrase == 1) {
                b.addBeatCueAt(bar, 1f, GROUND_Y);
                b.addPlatformAt(bar, 1.5f, 2.0f, 90f);
                if (bar + 1 <= lastPlayableBar) {
                    b.addPlatformJumpCueAt(bar, 3f, 90f);
                    b.addPlatformAt(bar, 3.5f, 2.0f, 165f);
                    b.addPlatformJumpCueAt(bar + 1, 1f, 165f);
                    b.addSpikeAt(bar + 1, 2.5f, GROUND_Y);
                }
                bar += 2;
                continue;
            } else {
                b.addSpikeForJumpAt(bar, 1f);
                b.addSpikeForJumpAt(bar, 2f);
                b.addSpikeForJumpAt(bar, 4f);
            }
            bar++;
        }

        return b.build();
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

        /** Places a ground BeatCue on (bar, beatInBar) and centers a spike at the jump's apex. */
        public Builder addSpikeForJumpAt(int bar, float beatInBar) {
            float jumpBeat = config.barBeatToBeat(bar, beatInBar);
            addBeatCue(jumpBeat, GROUND_Y);
            addSpikeAtBeat(jumpBeat + config.getJumpDurationBeats() * 0.5f, GROUND_Y);
            return this;
        }

        public Builder addSpikeAt(int bar, float beatInBar, float baseY) {
            return addSpikeAtBeat(config.barBeatToBeat(bar, beatInBar), baseY);
        }

        public Builder addSpikeAtBeat(float centerBeat, float baseY) {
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

        public Builder addPlatformAt(int startBar, float startBeatInBar, float lengthBeats, float elevationAboveGround) {
            return addPlatform(config.barBeatToBeat(startBar, startBeatInBar), lengthBeats, elevationAboveGround);
        }

        public Builder addPlatform(float startBeat, float lengthBeats, float elevationAboveGround) {
            float x = beatToWorldX(startBeat);
            float width = lengthBeats * config.getPixelsPerBeat();
            float y = GROUND_Y + elevationAboveGround;
            platforms.add(new Obstacle(Obstacle.Type.PLATFORM, x, y, width, PLATFORM_HEIGHT));
            return this;
        }

        public Builder addPlatformJumpCueAt(int bar, float beatInBar, float platformElevation) {
            return addBeatCue(config.barBeatToBeat(bar, beatInBar), GROUND_Y + platformElevation + PLATFORM_HEIGHT);
        }

        public Builder addBeatCueAt(int bar, float beatInBar, float y) {
            return addBeatCue(config.barBeatToBeat(bar, beatInBar), y);
        }

        public Builder addBeatCue(float beat, float y) {
            beatCues.add(new BeatCue(
                    beat,
                    config.beatToBarNumber(beat),
                    config.beatToBeatInBar(beat),
                    beatToWorldX(beat),
                    y
            ));
            return this;
        }

        public LevelData build() {
            return new LevelData(config, platforms, spikes, spikeVisuals, beatCues);
        }
    }
}