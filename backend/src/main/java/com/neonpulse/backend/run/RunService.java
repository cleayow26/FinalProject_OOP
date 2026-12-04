package com.neonpulse.backend.run;

import com.neonpulse.backend.common.ApiException;
import com.neonpulse.backend.run.dto.RunResultResponse;
import com.neonpulse.backend.run.dto.SubmitRunRequest;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class RunService {

    private static final String DEFAULT_LEVEL = "neon-pulse-level-1";

    public record SubmissionResult(RunResultResponse response, boolean created) {}

    private final RunRepository runRepository;

    public RunService(RunRepository runRepository) {
        this.runRepository = runRepository;
    }

    public SubmissionResult submit(String displayName, SubmitRunRequest request) {
        var existing = runRepository.findByDisplayNameAndClientRunId(displayName, request.clientRunId());
        if (existing.isPresent()) {
            return new SubmissionResult(existing.get(), false);
        }

        String levelName = request.level() == null || request.level().isBlank() ? DEFAULT_LEVEL : request.level();
        if (runRepository.findLevelIdByName(levelName).isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Unknown level: " + levelName);
        }

        int score = ScorePolicy.compute(
                request.perfect(), request.good(), request.miss(), request.durationMs(), request.completed());
        RunResultResponse response;
        try {
            response = runRepository.insert(displayName, levelName, request, score);
        } catch (DuplicateKeyException ex) {
            return runRepository
                    .findByDisplayNameAndClientRunId(displayName, request.clientRunId())
                    .map(stored -> new SubmissionResult(stored, false))
                    .orElseThrow(() -> ex);
        }
        return new SubmissionResult(response, true);
    }

    public List<RunResultResponse> findAll() {
        return runRepository.findAllOrdered();
    }
}
