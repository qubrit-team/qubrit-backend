package qubrit_backend.interview;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InterviewRequest(@NotBlank String major, @NotNull InterviewQuestionBank.Type type,
		@Min(0) @Max(2) int level, @Min(1) @Max(7) int count, @Min(30) @Max(300) int secondsPerQuestion) {
}
