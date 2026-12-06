package com.neonpulse.client.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RunTallyTest {

    @Test
    void scoreMatchesTheLeaderboardFormula() {
        assertEquals(11650, new RunTally("r", "stage-3", 110, 3, 1, 1000L, true).score());
        assertEquals(11150, new RunTally("r", "stage-3", 110, 3, 1, 1000L, false).score());
    }
}
