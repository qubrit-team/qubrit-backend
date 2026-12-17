package qubrit_backend.report;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "신고", description = "문제/코멘트 오류 신고")
@RestController
@RequestMapping("/api/reports")
public class ReportController {

	private final ReportService service;

	public ReportController(ReportService service) {
		this.service = service;
	}

	@Operation(summary = "신고하기", description = "같은 대상을 다시 신고하면 내용이 바뀝니다.")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public void report(@AuthenticationPrincipal Long userId, @Valid @RequestBody ReportRequest req) {
		service.report(userId, req);
	}
}
