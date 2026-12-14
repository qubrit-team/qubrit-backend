package qubrit_backend.interview;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AnswerUpdate(@Size(max = 3000) String answer, @Min(0) @Max(3600) Integer seconds) {
}
