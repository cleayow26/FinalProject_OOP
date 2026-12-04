package com.neonpulse.backend.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.neonpulse.backend.common.ApiException;
import com.neonpulse.backend.run.dto.RunResultResponse;
import com.neonpulse.backend.run.dto.SubmitRunRequest;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class RunServiceTest {

    private static final String DISPLAY_NAME = "NeonRunner";

    @Mock
    private RunRepository runRepository;

    @InjectMocks
    private RunService runService;

    @Test
    void unknownLevelThrowsNotFound() {
        SubmitRunRequest request = request("unknown-level");
        when(runRepository.findLevelIdByName("unknown-level")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> runService.submit(DISPLAY_NAME, request))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
        verify(runRepository, never()).insert(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void duplicateClientRunIdReturnsStoredResponseWithoutInserting() {
        SubmitRunRequest request = request(null);
        RunResultResponse stored = storedResponse(42L, 900);
        when(runRepository.findByDisplayNameAndClientRunId(DISPLAY_NAME, "run-42"))
                .thenReturn(Optional.of(stored));

        RunService.SubmissionResult result = runService.submit(DISPLAY_NAME, request);

        assertThat(result.response()).isEqualTo(stored);
        assertThat(result.created()).isFalse();
        verify(runRepository, never()).insert(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void replayIgnoresChangedLevel() {
        SubmitRunRequest changed =
                new SubmitRunRequest(DISPLAY_NAME, "run-42", "does-not-exist", 1, 0, 0, 1000L, false);
        RunResultResponse stored = storedResponse(45L, 900);
        when(runRepository.findByDisplayNameAndClientRunId(DISPLAY_NAME, "run-42"))
                .thenReturn(Optional.of(stored));

        RunService.SubmissionResult result = runService.submit(DISPLAY_NAME, changed);

        assertThat(result.response()).isEqualTo(stored);
        assertThat(result.created()).isFalse();
        verify(runRepository, never()).findLevelIdByName(anyString());
        verify(runRepository, never()).insert(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void duplicateKeyRaceReturnsStoredResponseAsReplay() {
        SubmitRunRequest request = request(null);
        RunResultResponse stored = storedResponse(44L, 900);
        when(runRepository.findByDisplayNameAndClientRunId(DISPLAY_NAME, "run-42"))
                .thenReturn(Optional.empty(), Optional.of(stored));
        when(runRepository.findLevelIdByName("neon-pulse-level-1")).thenReturn(Optional.of(1L));
        when(runRepository.insert(DISPLAY_NAME, "neon-pulse-level-1", request, 900))
                .thenThrow(new DuplicateKeyException("uq_run_client"));

        RunService.SubmissionResult result = runService.submit(DISPLAY_NAME, request);

        assertThat(result.response()).isEqualTo(stored);
        assertThat(result.created()).isFalse();
    }

    @Test
    void duplicateKeyRaceRethrowsWhenStoredRunCannotBeRead() {
        SubmitRunRequest request = request(null);
        when(runRepository.findByDisplayNameAndClientRunId(DISPLAY_NAME, "run-42"))
                .thenReturn(Optional.empty());
        when(runRepository.findLevelIdByName("neon-pulse-level-1")).thenReturn(Optional.of(1L));
        when(runRepository.insert(DISPLAY_NAME, "neon-pulse-level-1", request, 900))
                .thenThrow(new DuplicateKeyException("uq_run_client"));

        assertThatThrownBy(() -> runService.submit(DISPLAY_NAME, request)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void newRunComputesScoreAndInsertsOnce() {
        SubmitRunRequest request = request(null);
        RunResultResponse created = storedResponse(43L, 900);
        when(runRepository.findLevelIdByName("neon-pulse-level-1")).thenReturn(Optional.of(1L));
        when(runRepository.findByDisplayNameAndClientRunId(DISPLAY_NAME, "run-42"))
                .thenReturn(Optional.empty());
        when(runRepository.insert(DISPLAY_NAME, "neon-pulse-level-1", request, 900))
                .thenReturn(created);

        RunService.SubmissionResult result = runService.submit(DISPLAY_NAME, request);

        assertThat(result.created()).isTrue();
        assertThat(result.response()).isEqualTo(created);
        verify(runRepository).insert(eq(DISPLAY_NAME), eq("neon-pulse-level-1"), eq(request), eq(900));
    }

    private static SubmitRunRequest request(String level) {
        return new SubmitRunRequest(DISPLAY_NAME, "run-42", level, 3, 2, 1, 60_000L, true);
    }

    private static RunResultResponse storedResponse(long id, int score) {
        return new RunResultResponse(
                id, DISPLAY_NAME, "run-42", "neon-pulse-level-1", 3, 2, 1, 60_000L, true, score, Instant.now());
    }
}
