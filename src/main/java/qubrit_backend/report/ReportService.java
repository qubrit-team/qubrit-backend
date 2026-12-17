package qubrit_backend.report;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.comment.SetCommentRepository;
import qubrit_backend.quiz.QuestionSetService;
import qubrit_backend.quiz.domain.QuestionRepository;

@Service
public class ReportService {

	private final ReportRepository reportRepository;
	private final QuestionSetService setService;
	private final QuestionRepository questionRepository;
	private final SetCommentRepository commentRepository;

	public ReportService(ReportRepository reportRepository, QuestionSetService setService,
			QuestionRepository questionRepository, SetCommentRepository commentRepository) {
		this.reportRepository = reportRepository;
		this.setService = setService;
		this.questionRepository = questionRepository;
		this.commentRepository = commentRepository;
	}

	@Transactional
	public void report(Long userId, ReportRequest req) {
		// 볼 수 있는 대상만 신고할 수 있다
		Long setId = switch (req.targetType()) {
			case SET -> req.targetId();
			case QUESTION -> questionRepository.findById(req.targetId())
					.orElseThrow(ReportService::notFound).getQuestionSet().getId();
			case COMMENT -> commentRepository.findById(req.targetId())
					.orElseThrow(ReportService::notFound).getSetId();
		};
		setService.requireViewable(userId, setId);
		Report report = reportRepository
				.findByReporterIdAndTargetTypeAndTargetId(userId, req.targetType(), req.targetId())
				.orElseGet(() -> new Report(userId, req.targetType(), req.targetId()));
		report.fill(req.reason(), req.description() == null ? null : req.description().strip());
		reportRepository.save(report);
	}

	private static ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "신고할 대상을 찾을 수 없습니다.");
	}
}
