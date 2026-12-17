package qubrit_backend.auth;

import java.util.List;

public record ProfileDto(String email, String nickname, String school, String department, Integer grade,
		Integer classNo, List<String> subjects) {
}
