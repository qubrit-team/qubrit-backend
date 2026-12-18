package qubrit_backend.study;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.quiz.AttemptService;
import qubrit_backend.quiz.QuestionSetService;
import qubrit_backend.quiz.domain.Question;
import qubrit_backend.quiz.domain.QuestionType;
import qubrit_backend.quiz.domain.QuestionChoice;
import qubrit_backend.quiz.domain.AttemptAnswerRepository;
import qubrit_backend.quiz.domain.AttemptAnswer;
import qubrit_backend.quiz.domain.QuestionSet;
import qubrit_backend.quiz.domain.WrongNote;
import qubrit_backend.quiz.domain.WrongNoteRepository;
import qubrit_backend.quiz.dto.AttemptDto;
import qubrit_backend.quiz.dto.PageResponse;

@Service
public class WrongNoteService {

	private static final int DEFAULT_RETRY_SIZE = 10;

	private final WrongNoteRepository wrongNoteRepository;
	private final QuestionSetService setService;
	private final AttemptService attemptService;
	private final AttemptAnswerRepository answerRepository;

	public WrongNoteService(WrongNoteRepository wrongNoteRepository, QuestionSetService setService,
			AttemptService attemptService, AttemptAnswerRepository answerRepository) {
		this.answerRepository = answerRepository;
		this.wrongNoteRepository = wrongNoteRepository;
		this.setService = setService;
		this.attemptService = attemptService;
	}

	// 두 번 이상 틀리면 반복 오답
	private static final int REPEATED = 2;

	@Transactional(readOnly = true)
	public PageResponse<WrongNoteDto> list(Long userId, String subject, boolean resolved, boolean repeated,
			int page, int size) {
		var result = wrongNoteRepository.findList(userId, subject == null ? "" : subject.trim(), resolved,
				repeated ? REPEATED : 0, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
		Map<Long, String> myAnswers = myAnswers(userId, result.getContent());
		return PageResponse.of(result, w -> toDto(w, myAnswers.get(w.getQuestion().getId())));
	}

	@Transactional(readOnly = true)
	public WrongNoteSummary summary(Long userId) {
		var weekStart = LocalDate.now(StudyStatsService.KST).with(DayOfWeek.MONDAY)
				.atStartOfDay(StudyStatsService.KST).toInstant();
		return new WrongNoteSummary(wrongNoteRepository.countByUserIdAndResolved(userId, false),
				wrongNoteRepository.countByUserIdAndResolvedTrueAndResolvedAtGreaterThanEqual(userId, weekStart),
				wrongNoteRepository.countByUserIdAndResolvedFalseAndWrongCountGreaterThanEqual(userId, REPEATED),
				wrongNoteRepository.countUnresolvedBySubject(userId).stream()
						.map(r -> new WrongNoteSummary.SubjectCount((String) r[0], (Long) r[1])).toList());
	}

	@Transactional
	public void writeMemo(Long userId, Long id, String memo) {
		requireMine(userId, id).writeMemo(memo == null || memo.isBlank() ? null : memo.strip());
	}

	@Transactional
	public void resolve(Long userId, Long id) {
		requireMine(userId, id).markResolved();
	}

	private WrongNote requireMine(Long userId, Long id) {
		return wrongNoteRepository.findById(id).filter(w -> w.getUserId().equals(userId))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "오답을 찾을 수 없습니다."));
	}

	/** 문제 id → 가장 최근에 틀린 답(객관식은 선택지 내용) */
	private Map<Long, String> myAnswers(Long userId, List<WrongNote> notes) {
		if (notes.isEmpty()) {
			return Map.of();
		}
		List<Long> ids = notes.stream().map(w -> w.getQuestion().getId()).toList();
		Map<Long, String> result = new HashMap<>();
		for (AttemptAnswer a : answerRepository.myWrongAnswers(userId, ids)) {
			Question q = a.getQuestion();
			Long key = q.getOriginQuestionId() != null && ids.contains(q.getOriginQuestionId()) ? q.getOriginQuestionId()
					: q.getId();
			String answer = a.getAnswerText() != null ? a.getAnswerText()
					: q.getChoices().stream().filter(c -> c.getId().equals(a.getSelectedChoiceId()))
							.map(QuestionChoice::getContent).findFirst().orElse(null);
			if (answer != null) {
				result.putIfAbsent(key, answer);
			}
		}
		return result;
	}

	private static WrongNoteDto toDto(WrongNote w, String myAnswer) {
		Question q = w.getQuestion();
		String correct = q.getType() == QuestionType.SHORT ? q.getAnswerText()
				: q.getChoices().stream().filter(QuestionChoice::isCorrect).map(QuestionChoice::getContent)
						.findFirst().orElse(null);
		return new WrongNoteDto(w.getId(), q.getId(), q.getQuestionSet().getId(), q.getQuestionSet().getTitle(),
				q.getQuestionSet().getSubject().getName(), q.getType(), q.getContent(), w.getWrongCount(),
				w.isResolved(), w.getLastWrongAt(), q.getPassage(), myAnswer, correct, q.getExplanation(),
				w.getMemo());
	}

	/**
	 * 아직 해결하지 못한 오답 문제로 복습 세트를 만들고 풀이를 시작한다.
	 * subject를 주지 않으면 해결 못 한 오답이 가장 많은 과목을 고른다.
	 */
	@Transactional
	public AttemptDto retry(Long userId, String subject, Integer size, Long wrongNoteId) {
		if (wrongNoteId != null) {
			Question question = requireMine(userId, wrongNoteId).getQuestion();
			String name = question.getQuestionSet().getSubject().getName();
			QuestionSet one = setService.createReviewSet(userId, name, "오답 다시 풀기 (" + name + ")", List.of(question));
			return attemptService.start(userId, one.getId());
		}
		String filter = subject == null ? "" : subject.trim();
		List<WrongNote> candidates = wrongNoteRepository.findRetryCandidates(userId, filter);
		if (candidates.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "복습할 오답이 없어요.");
		}
		String target = filter;
		if (target.isEmpty()) {
			Map<String, Long> bySubject = candidates.stream().collect(
					Collectors.groupingBy(w -> w.getQuestion().getQuestionSet().getSubject().getName(), Collectors.counting()));
			target = bySubject.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
		}
		String subjectName = target;
		List<Question> picked = candidates.stream()
				.filter(w -> w.getQuestion().getQuestionSet().getSubject().getName().equals(subjectName))
				.limit(size == null ? DEFAULT_RETRY_SIZE : Math.min(Math.max(size, 1), 30))
				.map(WrongNote::getQuestion).toList();
		QuestionSet set = setService.createReviewSet(userId, subjectName, "오답 노트 복습 (" + subjectName + ")", picked);
		return attemptService.start(userId, set.getId());
	}
}
