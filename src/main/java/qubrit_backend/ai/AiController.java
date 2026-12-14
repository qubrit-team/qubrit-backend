package qubrit_backend.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.material.Material;
import qubrit_backend.material.MaterialService;
import qubrit_backend.quiz.QuestionSetService;
import qubrit_backend.quiz.domain.QuestionType;
import qubrit_backend.quiz.dto.QuestionRequest;
import qubrit_backend.quiz.dto.SetDetail;

@Tag(name = "AI 출제", description = "자료/주제 기반 문제 생성 (결과는 초안 세트로 저장됨)")
@RestController
@RequestMapping("/api")
public class AiController {

	private static final int DEFAULT_COUNT = 5;

	private final QuestionGenerator generator;
	private final QuestionSetService setService;
	private final MaterialService materialService;

	public AiController(QuestionGenerator generator, QuestionSetService setService, MaterialService materialService) {
		this.generator = generator;
		this.setService = setService;
		this.materialService = materialService;
	}

	@Operation(summary = "자료 기반 AI 출제",
			description = "자료에서 문제를 만들어 DRAFT 세트로 저장합니다. 검토/수정 후 /api/sets/{id}/publish로 발행하세요. Gemini 호출 때문에 수십 초 걸릴 수 있습니다.")
	@PostMapping("/materials/{id}/generate")
	@ResponseStatus(HttpStatus.CREATED)
	public SetDetail fromMaterial(@AuthenticationPrincipal Long userId, @PathVariable Long id,
			@Valid @RequestBody(required = false) GenerateRequest req) {
		Material m = materialService.requireViewable(userId, id);
		String text = m.getExtractedText();
		if (text == null && m.getContentType().contains("word")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"이 문서에서는 글을 읽을 수 없어요. DOCX나 PDF로 다시 올려 주세요.");
		}
		GeminiClient.Attachment attachment = text != null ? null
				: new GeminiClient.Attachment(m.getContentType(), materialService.read(m));
		GenerateRequest r = req == null ? new GenerateRequest(null, null, null, null, null, null, null) : req;
		String pages = pages(m, r.pageFrom(), r.pageTo());
		Map<QuestionType, Integer> quota = quota(r.mcqCount(), r.shortCount());
		List<QuestionRequest> questions = generator.generate(m.getSubject().getName(), text, attachment, null,
				quota == null ? count(r.count()) : total(quota), quota == null ? types(r.types()) : List.copyOf(quota.keySet()),
				difficulty(r.difficulty()), quota, pages);
		return setService.createDraft(userId, m.getSubject().getName(), "[AI] " + m.getTitle(), m.getId(), questions);
	}

	@Operation(summary = "주제 기반 AI 출제", description = "자료 없이 과목과 주제만으로 문제를 만들어 DRAFT 세트로 저장합니다.")
	@PostMapping("/ai/generate")
	@ResponseStatus(HttpStatus.CREATED)
	public SetDetail fromTopic(@AuthenticationPrincipal Long userId, @Valid @RequestBody TopicGenerateRequest req) {
		Map<QuestionType, Integer> quota = quota(req.mcqCount(), req.shortCount());
		List<QuestionRequest> questions = generator.generate(req.subject().trim(), null, null, req.topic().trim(),
				quota == null ? count(req.count()) : total(quota), quota == null ? types(req.types()) : List.copyOf(quota.keySet()),
				difficulty(req.difficulty()), quota, null);
		return setService.createDraft(userId, req.subject(), "[AI] " + req.topic().trim(), null, questions);
	}

	private static Map<QuestionType, Integer> quota(Integer mcq, Integer shortAnswer) {
		if (mcq == null && shortAnswer == null) {
			return null;
		}
		Map<QuestionType, Integer> quota = new LinkedHashMap<>();
		if (mcq != null && mcq > 0) {
			quota.put(QuestionType.MCQ, mcq);
		}
		if (shortAnswer != null && shortAnswer > 0) {
			quota.put(QuestionType.SHORT, shortAnswer);
		}
		if (quota.isEmpty() || total(quota) > 20) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "문제 수는 1~20개여야 합니다.");
		}
		return quota;
	}

	private static int total(Map<QuestionType, Integer> quota) {
		return quota.values().stream().mapToInt(Integer::intValue).sum();
	}

	private static String pages(Material m, Integer from, Integer to) {
		if (from == null && to == null) {
			return null;
		}
		if (!"application/pdf".equals(m.getContentType()) || (from != null && to != null && from > to)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "쪽 범위를 확인해 주세요. PDF 자료만 지정할 수 있습니다.");
		}
		return (from == null ? 1 : from) + "쪽부터 " + (to == null ? "마지막 쪽" : to + "쪽") + "까지";
	}

	private static int count(Integer c) { return c == null ? DEFAULT_COUNT : c; }

	private static List<QuestionType> types(List<QuestionType> t) {
		return t == null || t.isEmpty() ? List.of(QuestionType.MCQ, QuestionType.SHORT) : t;
	}

	private static Difficulty difficulty(Difficulty d) { return d == null ? Difficulty.MEDIUM : d; }
}
