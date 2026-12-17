package qubrit_backend.comment;

import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "코멘트", description = "문제 세트 코멘트와 답글")
@RestController
@RequestMapping("/api")
public class CommentController {

	private final CommentService service;

	public CommentController(CommentService service) {
		this.service = service;
	}

	@Operation(summary = "코멘트 목록", description = "sort=latest(기본)/likes, type=QUESTION/ERROR로 거를 수 있습니다.")
	@GetMapping("/sets/{setId}/comments")
	public List<CommentDto> list(@AuthenticationPrincipal Long userId, @PathVariable Long setId,
			@RequestParam(defaultValue = "latest") String sort, @RequestParam(required = false) CommentType type) {
		return service.list(userId, setId, sort, type);
	}

	@Operation(summary = "코멘트/답글 작성")
	@PostMapping("/sets/{setId}/comments")
	@ResponseStatus(HttpStatus.CREATED)
	public CommentDto create(@AuthenticationPrincipal Long userId, @PathVariable Long setId,
			@Valid @RequestBody CommentRequest req) {
		return service.create(userId, setId, req);
	}

	@Operation(summary = "내 코멘트 삭제")
	@DeleteMapping("/comments/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		service.delete(userId, id);
	}

	@Operation(summary = "코멘트 좋아요 토글")
	@PostMapping("/comments/{id}/like")
	public Map<String, Boolean> like(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		return Map.of("liked", service.toggleLike(userId, id));
	}
}
