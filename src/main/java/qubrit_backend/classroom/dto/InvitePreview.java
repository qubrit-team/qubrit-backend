package qubrit_backend.classroom.dto;

import java.util.List;

public record InvitePreview(Long id, String name, String school, Integer grade, List<String> subjects,
		String ownerNickname, int memberCount, int examCount, int friendCount, boolean joined) {
}
