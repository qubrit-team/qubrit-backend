package qubrit_backend.quiz.dto;

import java.time.Instant;
import java.util.List;

public record SetDetail(SetSummary info, List<QuestionDto> questions, Author author, long likeCount, long commentCount) {

	public record Author(String nickname, String department, Integer grade, Integer classNo, long setCount,
			Instant updatedAt) {
	}
}
