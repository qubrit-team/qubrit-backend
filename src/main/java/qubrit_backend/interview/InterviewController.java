package qubrit_backend.interview;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "면접 연습", description = "전공별 질문으로 연습하고 답변을 기록합니다 (AI 평가는 아직 없음)")
@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

	private final InterviewRepository repository;
	private final InterviewQuestionBank bank;

	public InterviewController(InterviewRepository repository, InterviewQuestionBank bank) {
		this.repository = repository;
		this.bank = bank;
	}

	@Operation(summary = "질문이 준비된 전공")
	@GetMapping("/majors")
	public List<String> majors() {
		return bank.majors();
	}

	@Operation(summary = "연습 시작")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	public InterviewDto start(@AuthenticationPrincipal Long userId, @Valid @RequestBody InterviewRequest req) {
		if (!bank.supports(req.major())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "아직 질문이 없는 전공입니다.");
		}
		Interview interview = new Interview(userId, req.major(), req.type(), req.level(), req.secondsPerQuestion());
		bank.pick(req.major(), req.type(), req.level(), req.count()).forEach(interview::ask);
		return toDto(repository.save(interview));
	}

	@Operation(summary = "답변 저장")
	@PutMapping("/{id}/answers/{position}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void answer(@AuthenticationPrincipal Long userId, @PathVariable Long id, @PathVariable int position,
			@Valid @RequestBody AnswerUpdate req) {
		InterviewAnswer item = mine(userId, id).getAnswers().stream().filter(a -> a.getPosition() == position)
				.findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "질문을 찾을 수 없습니다."));
		item.write(req.answer() == null || req.answer().isBlank() ? null : req.answer().strip(), req.seconds());
	}

	@Operation(summary = "연습 끝내기")
	@PostMapping("/{id}/finish")
	@Transactional
	public InterviewDto finish(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		Interview interview = mine(userId, id);
		interview.finish();
		return toDto(interview);
	}

	@Operation(summary = "연습 기록", description = "최신순")
	@GetMapping
	@Transactional(readOnly = true)
	public List<InterviewDto> history(@AuthenticationPrincipal Long userId) {
		return repository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(InterviewController::toDto).toList();
	}

	@Operation(summary = "연습 상세")
	@GetMapping("/{id}")
	@Transactional(readOnly = true)
	public InterviewDto get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		return toDto(mine(userId, id));
	}

	private Interview mine(Long userId, Long id) {
		return repository.findById(id).filter(i -> i.getUserId().equals(userId))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "면접 기록을 찾을 수 없습니다."));
	}

	private static InterviewDto toDto(Interview i) {
		List<InterviewDto.Item> items = i.getAnswers().stream()
				.map(a -> new InterviewDto.Item(a.getPosition(), a.getQuestion(), a.getAnswer(), a.getSeconds()))
				.toList();
		return new InterviewDto(i.getId(), i.getMajor(), i.getType(), i.getLevel(), i.getSecondsPerQuestion(),
				i.getCreatedAt(), i.getFinishedAt(),
				(int) items.stream().filter(x -> x.answer() != null).count(), items);
	}
}
