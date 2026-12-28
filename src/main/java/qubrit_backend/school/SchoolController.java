package qubrit_backend.school;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "학교", description = "학교 이름 검색")
@RestController
@RequestMapping("/api/schools")
public class SchoolController {

	private static final int LIMIT = 8;

	private final SchoolRepository repository;
	private final SchoolRequestRepository requestRepository;
	private final NeisClient neisClient;

	public SchoolController(SchoolRepository repository, SchoolRequestRepository requestRepository,
			NeisClient neisClient) {
		this.neisClient = neisClient;
		this.requestRepository = requestRepository;
		this.repository = repository;
	}

	@Operation(summary = "학교 이름 검색", description = "이름에 검색어가 들어간 학교를 최대 8개 돌려줍니다. 검색어가 비어 있으면 빈 배열입니다.")
	@ApiResponse(responseCode = "200", description = "검색 성공")
	@GetMapping
	public List<SchoolDto> search(@RequestParam(defaultValue = "") String query) {
		String q = query.replaceAll("\\s+", "");
		if (q.isEmpty()) {
			return List.of();
		}
		return repository.findByNameContainingIgnoreCaseOrderByNameAsc(q, PageRequest.of(0, LIMIT)).stream()
				.map(s -> new SchoolDto(s.getId(), s.getName(), s.getRegion(), typeOf(s.getName())))
				.toList();
	}

	@Operation(summary = "학교의 올해 학과 목록", description = "나이스 학급정보에서 가져옵니다. 못 찾으면 빈 배열입니다.")
	@GetMapping("/departments")
	public List<String> departments(@RequestParam String name) {
		String school = name.strip();
		return school.isEmpty() || school.length() > 50 ? List.of() : neisClient.departments(school);
	}

	public record NewSchool(@NotBlank @Size(max = 50) String name) {
	}

	@Operation(summary = "학교 등록 요청")
	@PostMapping("/requests")
	@ResponseStatus(HttpStatus.CREATED)
	public void request(@AuthenticationPrincipal Long userId, @Valid @RequestBody NewSchool req) {
		requestRepository.save(new SchoolRequest(userId, req.name().strip()));
	}

	private static String typeOf(String name) {
		if (name.endsWith("초등학교")) {
			return "초등학교";
		}
		if (name.endsWith("중학교")) {
			return "중학교";
		}
		return name.contains("마이스터") ? "마이스터고" : "고등학교";
	}
}
