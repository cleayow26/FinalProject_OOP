package com.neonpulse.client.model;

import java.time.Instant;
import java.util.UUID;

public record SavedScore(UUID runId, String displayName, int score, Instant submittedAt) {
}
