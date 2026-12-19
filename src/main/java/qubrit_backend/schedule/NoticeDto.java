package qubrit_backend.schedule;

import java.time.Instant;

public record NoticeDto(Long classroomId, String classroomName, String content, Instant createdAt) {
}
