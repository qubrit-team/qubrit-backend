package qubrit_backend.quiz.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import qubrit_backend.ai.Difficulty;
import qubrit_backend.quiz.domain.Visibility;

@Schema(description = "문제 세트 생성/수정 요청 (수정 시 questions는 무시)")
public record SetRequest(
		@NotBlank @Size(max = 100) String title,
		@Size(max = 500) String description,
		@Schema(description = "과목 이름", example = "파이썬") @NotBlank String subject,
		@Schema(description = "공개 범위, 생략하면 PUBLIC") Visibility visibility,
		@Valid @Size(max = 100) List<QuestionRequest> questions,
		@Schema(description = "우리 학급에만 공개, true면 visibility는 무시") Boolean classroomOnly,
		@Schema(example = "자료형 > 리스트") @Size(max = 100) String category,
		@Size(max = 5) List<@NotBlank @Size(max = 20) String> tags,
		@Schema(description = "생략하면 내 학과") @Size(max = 40) String department,
		@Schema(description = "생략하면 내 학년") @Min(1) @Max(6) Integer grade,
		@Schema(description = "출제자가 고른 난이도, 풀이 기록이 쌓이기 전까지 표시") Difficulty difficulty) {
}
