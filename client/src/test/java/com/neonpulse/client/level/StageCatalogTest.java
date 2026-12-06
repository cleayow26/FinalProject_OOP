package com.neonpulse.client.level;

import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.Obstacle;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StageCatalogTest {

    @Test
    void mapsThreeStagesToThreeDifferentSongs() {
        assertEquals(3, StageCatalog.count());

        SongConfig first = StageCatalog.song(0);
        SongConfig second = StageCatalog.song(1);
        SongConfig third = StageCatalog.song(2);

        assertEquals("bgm_stage1", first.getMusicKey());
        assertEquals("bgm_stage2", second.getMusicKey());
        assertEquals("bgm_stage3", third.getMusicKey());

        assertNotEquals(first.getMusicKey(), second.getMusicKey());
        assertNotEquals(second.getMusicKey(), third.getMusicKey());

        assertEquals(120f, first.getBpm(), 0.01f);
        assertEquals(192f, second.getBpm(), 0.01f);
        assertEquals(156f, third.getBpm(), 0.01f);
    }

    @Test
    void chartDurationsMatchTheStageConfigs() {
        assertEquals(128.00f, endSeconds(0), 0.01f);
        assertEquals(161.25f, endSeconds(1), 0.01f);
        assertEquals(140.00f, endSeconds(2), 0.01f);
    }

    @Test
    void everyCueSpikeAndPlatformStartSitsOnAWholeBeat() {
        for (int level = 0; level < StageCatalog.count(); level++) {
            LevelData data = StageCatalog.levelFor(level);
            float pixelsPerBeat = data.getConfig().getPixelsPerBeat();

            assertTrue(!data.getBeatCues().isEmpty(),
                    "stage " + (level + 1) + " must contain cues");
            assertTrue(!data.getSpikeVisuals().isEmpty(),
                    "stage " + (level + 1) + " must contain spikes");
            assertTrue(!data.getPlatforms().isEmpty(),
                    "stage " + (level + 1) + " must contain platforms");

            Set<Long> cueBeats = new HashSet<>();
            for (BeatCue cue : data.getBeatCues()) {
                long beat = Math.round(cue.getBeat());
                assertTrue(Math.abs(cue.getBeat() - beat) < 0.0001f,
                        "cue is off-beat: " + cue.getBeat());
                assertTrue(cueBeats.add(beat),
                        "duplicate cue at beat " + beat);
            }

            Set<Long> spikeBeats = new HashSet<>();
            for (Rectangle spike : data.getSpikeVisuals()) {
                float beat = spikeBeat(spike, pixelsPerBeat);
                long wholeBeat = Math.round(beat);
                assertTrue(Math.abs(beat - wholeBeat) < 0.0001f,
                        "spike is off-beat at beat " + beat);
                assertTrue(spikeBeats.add(wholeBeat),
                        "duplicate spike at beat " + wholeBeat);
            }

            for (Obstacle platform : data.getPlatforms()) {
                Rectangle box = platform.getHitbox();
                float startBeat = (box.x - LevelData.PLAYER_X - LevelData.PLAYER_SIZE / 2f)
                        / pixelsPerBeat;
                long wholeBeat = Math.round(startBeat);
                assertTrue(Math.abs(startBeat - wholeBeat) < 0.0001f,
                        "platform starts off-beat at beat " + startBeat);

                float lengthBeats = box.width / pixelsPerBeat;
                assertTrue(Math.abs(lengthBeats - Math.round(lengthBeats)) < 0.0001f,
                        "platform length is not a whole beat: " + lengthBeats);
            }
        }
    }

    @Test
    void jumpCueSpikeSitsExactlyOneWholeBeatLater() {
        LevelData.Builder builder = new LevelData.Builder(StageCatalog.song(0));
        builder.addDoubleJumpBar(2);
        LevelData data = builder.build();

        assertEquals(2, data.getBeatCues().size());
        assertEquals(2, data.getSpikeVisuals().size());

        float pixelsPerBeat = data.getConfig().getPixelsPerBeat();
        for (int i = 0; i < data.getBeatCues().size(); i++) {
            float cueBeat = data.getBeatCues().get(i).getBeat();
            float spikeBeat = spikeBeat(data.getSpikeVisuals().get(i), pixelsPerBeat);
            assertEquals(cueBeat + 1f, spikeBeat, 0.0001f);
        }
    }

    @Test
    void platformBarKeepsLandingAndTakeOffOnWholeBeats() {
        LevelData.Builder builder = new LevelData.Builder(StageCatalog.song(0));
        builder.addPlatformBar(3);
        LevelData data = builder.build();

        assertEquals(2, data.getBeatCues().size());
        assertEquals(1, data.getSpikeVisuals().size());
        assertEquals(1, data.getPlatforms().size());

        // Bar 3, beat 1 is beat 8: the jump onto the platform.
        assertEquals(8f, data.getBeatCues().get(0).getBeat(), 0.0001f);
        // The raised take-off is bar 3, beat 4 (beat 11).
        assertEquals(11f, data.getBeatCues().get(1).getBeat(), 0.0001f);
        assertEquals(LevelData.GROUND_Y, data.getBeatCues().get(0).getY(), 0.0001f);
        assertEquals(
                LevelData.GROUND_Y + 90f + LevelData.PLATFORM_HEIGHT,
                data.getBeatCues().get(1).getY(),
                0.0001f
        );

        float spikeBeat = spikeBeat(
                data.getSpikeVisuals().get(0),
                data.getConfig().getPixelsPerBeat()
        );
        assertEquals(12f, spikeBeat, 0.0001f);
    }

    @Test
    void stageOneAndTwoUseDifferentLengthCharts() {
        LevelData stageOne = StageCatalog.levelFor(0);
        LevelData stageTwo = StageCatalog.levelFor(1);

        assertNotEquals(stageOne.getBeatCues().size(), stageTwo.getBeatCues().size());
        assertTrue(stageTwo.getBeatCues().size() > stageOne.getBeatCues().size(),
                "the longer stage-2 song should contain more cues");
        assertTrue(stageOne.getSpikeVisuals().size() > 0);
        assertTrue(stageTwo.getSpikeVisuals().size() > stageOne.getSpikeVisuals().size());
    }

    @Test
    void syncopatedChartInputIsRejected() {
        LevelData.Builder builder = new LevelData.Builder(StageCatalog.song(0));
        assertThrows(IllegalArgumentException.class,
                () -> builder.addBeatCue(1.5f, LevelData.GROUND_Y));
        assertThrows(IllegalArgumentException.class,
                () -> builder.addSpikeAtBeat(2.5f, LevelData.GROUND_Y));
        assertThrows(IllegalArgumentException.class,
                () -> builder.addPlatform(3.5f, 2f, 90f));
    }

    private float spikeBeat(Rectangle spike, float pixelsPerBeat) {
        float centerX = spike.x + spike.width / 2f;
        return (centerX - LevelData.PLAYER_X - LevelData.PLAYER_SIZE / 2f)
                / pixelsPerBeat;
    }

    private float endSeconds(int levelIndex) {
        SongConfig song = StageCatalog.song(levelIndex);
        return song.beatToSongTime(song.getEndBeat());
    }
}
