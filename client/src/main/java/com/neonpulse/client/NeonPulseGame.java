
package com.neonpulse.client;

import com.badlogic.gdx.Game;
import com.neonpulse.client.screens.MainMenuScreen;
import com.neonpulse.client.systems.AudioManager;

public class NeonPulseGame extends Game {

    @Override
    public void create() {
        AudioManager.getInstance().init();
        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void dispose() {
        super.dispose();
        AudioManager.getInstance().dispose();
    }
    
}
