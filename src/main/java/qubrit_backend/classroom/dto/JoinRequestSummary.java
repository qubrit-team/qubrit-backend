package qubrit_backend.classroom.dto;

import java.time.Instant;

public record JoinRequestSummary(Long id, Long userId, String nickname, Instant requestedAt, String via) {
}
