package com.neonpulse.client.backend;

import com.neonpulse.client.model.RankedScore;
import com.neonpulse.client.model.SavedScore;
import com.neonpulse.client.model.ScoreSubmission;

import java.util.List;

public interface BackendGateway {
    SavedScore submit(ScoreSubmission submission);

    List<RankedScore> getLeaderboard(int limit);
}
