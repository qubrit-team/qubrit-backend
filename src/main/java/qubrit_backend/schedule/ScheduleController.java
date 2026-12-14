package qubrit_backend.schedule;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.classroom.domain.Classroom;
import qubrit_backend.classroom.domain.ClassroomNoticeRepository;
import qubrit_backend.classroom.domain.ClassroomRepository;

@Tag(name = "시험 일정·공지", description = "홈 화면의 D-day와 학급 공지")
@RestController
@RequestMapping("/api")
public class ScheduleController {

	private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
	private static final int NOTICE_LIMIT = 5;

	private final ExamScheduleRepository scheduleRepository;
	private final ClassroomRepository classroomRepository;
	private final ClassroomNoticeRepository noticeRepository;

	public ScheduleController(ExamScheduleRepository scheduleRepository, ClassroomRepository classroomRepository,
			ClassroomNoticeRepository noticeRepository) {
		this.scheduleRepository = scheduleRepository;
		this.classroomRepository = classroomRepository;
		this.noticeRepository = noticeRepository;
	}

	@Operation(summary = "다가오는 내 시험 일정", description = "오늘 이후 일정을 가까운 순으로 돌려줍니다.")
	@GetMapping("/schedules")
	public List<ScheduleDto> schedules(@AuthenticationPrincipal Long userId) {
		LocalDate today = LocalDate.now(ZONE);
		return scheduleRepository.findByUserIdAndDateGreaterThanEqualOrderByDateAscIdAsc(userId, today).stream()
				.map(s -> toDto(s, today)).toList();
	}

	@Operation(summary = "시험 일정 추가")
	@PostMapping("/schedules")
	@ResponseStatus(HttpStatus.CREATED)
	public ScheduleDto add(@AuthenticationPrincipal Long userId, @Valid @RequestBody ScheduleRequest req) {
		String period = req.period() == null || req.period().isBlank() ? null : req.period().strip();
		ExamSchedule saved = scheduleRepository
				.save(new ExamSchedule(userId, req.title().strip(), req.date(), period));
		return toDto(saved, LocalDate.now(ZONE));
	}

	@Operation(summary = "시험 일정 삭제")
	@DeleteMapping("/schedules/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		ExamSchedule schedule = scheduleRepository.findById(id).filter(s -> s.getUserId().equals(userId))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "일정을 찾을 수 없습니다."));
		scheduleRepository.delete(schedule);
	}

	@Operation(summary = "내 학급의 최근 공지")
	@GetMapping("/notices")
	@Transactional(readOnly = true)
	public List<NoticeDto> notices(@AuthenticationPrincipal Long userId) {
		Map<Long, Classroom> rooms = classroomRepository.findJoinedBy(userId).stream()
				.collect(Collectors.toMap(Classroom::getId, Function.identity()));
		if (rooms.isEmpty()) {
			return List.of();
		}
		return noticeRepository.findByClassroomIdInOrderByCreatedAtDesc(List.copyOf(rooms.keySet())).stream()
				.limit(NOTICE_LIMIT)
				.map(n -> new NoticeDto(n.getClassroomId(), rooms.get(n.getClassroomId()).getName(), n.getContent(),
						n.getCreatedAt()))
				.toList();
	}

	private static ScheduleDto toDto(ExamSchedule s, LocalDate today) {
		return new ScheduleDto(s.getId(), s.getTitle(), s.getDate(), s.getPeriod(),
				(int) ChronoUnit.DAYS.between(today, s.getDate()));
	}
}
