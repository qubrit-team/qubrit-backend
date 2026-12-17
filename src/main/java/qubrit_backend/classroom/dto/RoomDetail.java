package qubrit_backend.classroom.dto;

import java.time.Instant;
import java.util.List;

public record RoomDetail(Long id, String name, String school, Integer grade, Integer classNo, List<String> subjects,
		int memberCount, String ownerNickname, boolean owner, boolean canUpload, String joinCode,
		Instant codeExpiresAt, String joinMode, Notice notice, Assignment assignment, int requestCount) {

	public record Notice(String content, Instant createdAt) {
	}

	/** 마감 전 과제 중 가장 가까운 것 */
	public record Assignment(Long id, String title, Instant dueAt, int dday, Long setId, int completedCount,
			boolean done) {
	}
}
