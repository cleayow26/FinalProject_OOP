package com.neonpulse.client.backend;

import com.neonpulse.client.model.PlayerAccount;

public interface AuthGateway {
    PlayerAccount register(String username, String password);

    PlayerAccount login(String username, String password);
}
