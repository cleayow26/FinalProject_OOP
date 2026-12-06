package com.neonpulse.client.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.util.HashMap;
import java.util.Map;

public class AudioManager {
    public static final float DEFAULT_MUSIC_VOLUME = 0.75f;
    public static final float DEFAULT_SFX_VOLUME = 0.85f;

    private static AudioManager instance;

    private final Map<String, Sound> soundMap;
    private final Map<String, Music> musicMap;
    private Music currentMusic;
    private String currentMusicKey;
    private float musicVolume = DEFAULT_MUSIC_VOLUME;
    private float sfxVolume = DEFAULT_SFX_VOLUME;

    private AudioManager() {
        soundMap = new HashMap<>();
        musicMap = new HashMap<>();
    }

    public static AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    public void registerSound(String key, String filename) {
        if (soundMap.containsKey(key) || filename == null || filename.isBlank()) {
            return;
        }
        if (Gdx.audio != null && Gdx.files != null) {
            FileHandle file = Gdx.files.internal(filename);
            if (file.exists() && !file.isDirectory()) {
                soundMap.put(key, Gdx.audio.newSound(file));
                return;
            }
        }
        System.out.println("No SFX: " + filename);
    }

    public void registerMusic(String key, String filename) {
        if (musicMap.containsKey(key) || filename == null || filename.isBlank()) {
            return;
        }
        if (Gdx.audio != null && Gdx.files != null) {
            FileHandle file = Gdx.files.internal(filename);
            if (file.exists() && !file.isDirectory()) {
                musicMap.put(key, Gdx.audio.newMusic(file));
                return;
            }
        }
        System.out.println("No BGM: " + filename);
    }

    public Sound getSound(String key) {
        return soundMap.get(key);
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setMusicVolume(float volume) {
        musicVolume = clampVolume(volume);
        if (currentMusic != null) {
            currentMusic.setVolume(musicVolume);
        }
    }

    public void setSfxVolume(float volume) {
        sfxVolume = clampVolume(volume);
    }

    private static float clampVolume(float volume) {
        return Math.max(0f, Math.min(1f, volume));
    }

    public Music getMusic(String key) {
        return musicMap.get(key);
    }

    public boolean hasMusic(String key) {
        return musicMap.containsKey(key);
    }

    public void playSound(String key) {
        Sound sound = getSound(key);
        if (sound != null) {
            sound.play(sfxVolume);
        }
    }

    public void playMusic(String key) {
        playMusic(key, 0f);
    }

    public void playMusic(String key, float startTimeSeconds) {
        Music next = getMusic(key);
        stopMusic();
        if (next == null) {
            System.out.println("Music not registered: " + key);
            return;
        }
        currentMusic = next;
        currentMusicKey = key;
        next.setLooping(false);
        next.setVolume(musicVolume);
        next.play();
        if (startTimeSeconds > 0f) {
            next.setPosition(startTimeSeconds);
        }
    }

    public void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) {
            currentMusic.pause();
        }
    }

    public void resumeMusic() {
        if (currentMusic != null && !currentMusic.isPlaying()) {
            currentMusic.play();
        }
    }

    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic = null;
            currentMusicKey = null;
        }
    }

    public boolean isMusicPlaying() {
        return currentMusic != null && currentMusic.isPlaying();
    }

    public float getMusicPosition() {
        return currentMusic != null ? currentMusic.getPosition() : -1f;
    }

    public String getCurrentMusicKey() {
        return currentMusicKey;
    }

    public void init() {
        registerMusic("bgm_stage1", "Music/stage1.ogg");
        registerMusic("bgm_stage2", "Music/stage2.ogg");
        registerMusic("bgm_stage3", "Music/secret.ogg");

        // Placeholder
        registerSound("sfx_die", "");
    }

    public void dispose() {
        stopMusic();
        for (Sound sound : soundMap.values()) {
            sound.dispose();
        }
        for (Music music : musicMap.values()) {
            music.dispose();
        }
        soundMap.clear();
        musicMap.clear();
    }
}