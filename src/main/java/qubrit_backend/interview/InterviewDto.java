package qubrit_backend.interview;

import java.time.Instant;
import java.util.List;

public record InterviewDto(Long id, String major, InterviewQuestionBank.Type type, int level,
		int secondsPerQuestion, Instant createdAt, Instant finishedAt, int answeredCount, List<Item> questions) {

	public record Item(int position, String question, String answer, Integer seconds) {
	}
}
