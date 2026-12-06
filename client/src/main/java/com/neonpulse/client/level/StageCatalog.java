package com.neonpulse.client.level;

import com.neonpulse.client.systems.SongConfig;

import java.util.List;

public final class StageCatalog {

    public record Stage(
            int index,
            String name,
            String difficulty,
            String description,
            SongConfig song
    ) {
    }

    private static final List<Stage> STAGES = List.of(
            new Stage(0, "NEON CITY", "EASY",
                    "Start your rhythm journey.", SongConfig.stage1()),
            new Stage(1, "CYBER RUSH", "NORMAL",
                    "Challenge your timing and reflexes.", SongConfig.stage2()),
            new Stage(2, "PULSE DIMENSION", "HARD",
                    "Master the ultimate rhythm challenge.", SongConfig.stage3())
    );

    private StageCatalog() {
    }

    public static int count() {
        return STAGES.size();
    }

    public static int clamp(int levelIndex) {
        return Math.max(0, Math.min(STAGES.size() - 1, levelIndex));
    }

    public static Stage stage(int levelIndex) {
        return STAGES.get(clamp(levelIndex));
    }

    public static SongConfig song(int levelIndex) {
        return stage(levelIndex).song();
    }

    public static LevelData levelFor(int levelIndex) {
        return LevelData.createStageLevel(song(levelIndex));
    }

    public static int indexOf(SongConfig config) {
        if (config == null) {
            return 0;
        }
        for (Stage stage : STAGES) {
            if (stage.song().getId().equals(config.getId())) {
                return stage.index();
            }
        }
        return 0;
    }
}
