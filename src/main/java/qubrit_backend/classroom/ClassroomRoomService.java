package qubrit_backend.classroom;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import qubrit_backend.auth.domain.User;
import qubrit_backend.auth.domain.UserRepository;
import qubrit_backend.classroom.domain.*;
import qubrit_backend.classroom.dto.*;
import qubrit_backend.quiz.domain.*;

/** 학급 방 화면(피드, 학교 기출, 친구 문제, 멤버)과 초대. */
@Service
public class ClassroomRoomService {

	private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
	private static final int NEWS_DAYS = 7;

	private final ClassroomRepository classroomRepository;
	private final ClassroomMemberRepository memberRepository;
	private final ClassroomSetRepository classroomSetRepository;
	private final ClassroomAssignmentRepository assignmentRepository;
	private final ClassroomNoticeRepository noticeRepository;
	private final ClassroomJoinRequestRepository joinRequestRepository;
	private final ClassroomInviteRepository inviteRepository;
	private final UserRepository userRepository;
	private final QuestionSetRepository setRepository;
	private final AttemptRepository attemptRepository;
	private final AttemptAnswerRepository answerRepository;
	private final JoinCodes joinCodes;

	public ClassroomRoomService(ClassroomRepository classroomRepository, ClassroomMemberRepository memberRepository,
			ClassroomSetRepository classroomSetRepository, ClassroomAssignmentRepository assignmentRepository,
			ClassroomNoticeRepository noticeRepository, ClassroomJoinRequestRepository joinRequestRepository,
			ClassroomInviteRepository inviteRepository, UserRepository userRepository,
			QuestionSetRepository setRepository, AttemptRepository attemptRepository,
			AttemptAnswerRepository answerRepository, JoinCodes joinCodes) {
		this.classroomRepository = classroomRepository;
		this.memberRepository = memberRepository;
		this.classroomSetRepository = classroomSetRepository;
		this.assignmentRepository = assignmentRepository;
		this.noticeRepository = noticeRepository;
		this.joinRequestRepository = joinRequestRepository;
		this.inviteRepository = inviteRepository;
		this.userRepository = userRepository;
		this.setRepository = setRepository;
		this.attemptRepository = attemptRepository;
		this.answerRepository = answerRepository;
		this.joinCodes = joinCodes;
	}

	@Transactional(readOnly = true)
	public RoomDetail detail(Long userId, Long classroomId) {
		Classroom room = joinedRoom(userId, classroomId);
		boolean owner = room.isOwner(userId);
		List<Long> memberIds = memberRepository.memberIds(classroomId);
		RoomDetail.Notice notice = noticeRepository.findFirstByClassroomIdOrderByCreatedAtDesc(classroomId)
				.map(n -> new RoomDetail.Notice(n.getContent(), n.getCreatedAt())).orElse(null);
		String subjects = room.getSubjects() == null || room.getSubjects().isBlank() ? room.getSubject()
				: room.getSubjects();
		return new RoomDetail(room.getId(), room.getName(), room.getSchool(), room.getGrade(), room.getClassNo(),
				List.of(subjects.split(",")), memberIds.size(), nickname(room.getOwnerId()), owner,
				owner || room.isMemberUploadAllowed(), room.getJoinCode(), room.getCodeExpiresAt(),
				room.getJoinMode() == null ? "CODE" : room.getJoinMode(), notice,
				nextAssignment(classroomId, userId, memberIds),
				owner ? joinRequestRepository.findByClassroomIdOrderByRequestedAtAsc(classroomId).size() : 0);
	}

	private RoomDetail.Assignment nextAssignment(Long classroomId, Long userId, List<Long> memberIds) {
		LocalDate today = LocalDate.now(ZONE);
		ClassroomAssignment next = assignmentRepository.findByClassroomIdOrderByDueAtAsc(classroomId).stream()
				.filter(a -> !a.getDueAt().isBefore(Instant.now())).findFirst().orElse(null);
		if (next == null) {
			return null;
		}
		List<Attempt> done = next.getSetId() == null ? List.of()
				: attemptRepository.findBySetsAndUsers(List.of(next.getSetId()), memberIds).stream()
						.filter(a -> a.getStatus() == AttemptStatus.DONE).toList();
		return new RoomDetail.Assignment(next.getId(), next.getTitle(), next.getDueAt(), dday(today, next.getDueAt()),
				next.getSetId(), (int) done.stream().map(Attempt::getUserId).distinct().count(),
				done.stream().anyMatch(a -> a.getUserId().equals(userId)));
	}

	/** 학급에 올라온 문제 (kind가 없으면 전부) */
	@Transactional(readOnly = true)
	public List<RoomSet> sets(Long userId, Long classroomId, String kind) {
		joinedRoom(userId, classroomId);
		List<ClassroomSet> shared = classroomSetRepository.findByClassroomIdOrderBySharedAtDesc(classroomId).stream()
				.filter(s -> kind == null || kind.isBlank() || s.getKind().equals(kind)).toList();
		if (shared.isEmpty()) {
			return List.of();
		}
		List<Long> memberIds = memberRepository.memberIds(classroomId);
		List<Long> setIds = shared.stream().map(ClassroomSet::getSetId).toList();
		Map<Long, QuestionSet> sets = setRepository.findAllById(setIds).stream()
				.collect(Collectors.toMap(QuestionSet::getId, Function.identity()));
		Map<Long, List<Attempt>> attempts = attemptRepository.findBySetsAndUsers(setIds, memberIds).stream()
				.collect(Collectors.groupingBy(a -> a.getQuestionSet().getId()));
		Map<Long, Instant> due = new HashMap<>();
		for (ClassroomAssignment a : assignmentRepository.findByClassroomIdOrderByDueAtAsc(classroomId)) {
			if (a.getSetId() != null && !a.getDueAt().isBefore(Instant.now())) {
				due.putIfAbsent(a.getSetId(), a.getDueAt());
			}
		}
		List<Long> myRunning = attempts.values().stream().flatMap(List::stream)
				.filter(a -> a.getUserId().equals(userId) && a.getStatus() == AttemptStatus.IN_PROGRESS)
				.map(Attempt::getId).toList();
		Map<Long, Long> answered = myRunning.isEmpty() ? Map.of()
				: answerRepository.countByAttempts(myRunning).stream()
						.collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));
		Map<Long, String> nicknames = nicknames(shared.stream().map(s -> uploader(s, sets)).toList());
		LocalDate today = LocalDate.now(ZONE);

		List<RoomSet> result = new ArrayList<>();
		for (ClassroomSet s : shared) {
			QuestionSet set = sets.get(s.getSetId());
			if (set == null) {
				continue; // 삭제된 세트
			}
			List<Attempt> mineAndOthers = attempts.getOrDefault(set.getId(), List.of());
			Attempt running = mineAndOthers.stream()
					.filter(a -> a.getUserId().equals(userId) && a.getStatus() == AttemptStatus.IN_PROGRESS)
					.findFirst().orElse(null);
			boolean done = mineAndOthers.stream()
					.anyMatch(a -> a.getUserId().equals(userId) && a.getStatus() == AttemptStatus.DONE);
			int solvers = (int) mineAndOthers.stream().filter(a -> a.getStatus() == AttemptStatus.DONE)
					.map(Attempt::getUserId).distinct().count();
			result.add(new RoomSet(set.getId(), s.getKind(), s.getExamTerm(), set.getTitle(),
					set.getSubject().getName(), set.getGrade(), set.visibleQuestions().size(), average(mineAndOthers),
					solvers, due.containsKey(set.getId()) ? dday(today, due.get(set.getId())) : null,
					running == null ? null : answered.getOrDefault(running.getId(), 0L).intValue(), done,
					set.getStatus() == SetStatus.PUBLISHED, nicknames.get(uploader(s, sets)), s.getSharedAt()));
		}
		return result;
	}

	@Transactional
	public void share(Long userId, Long classroomId, ShareRequest req) {
		Classroom room = joinedRoom(userId, classroomId);
		if (!room.isOwner(userId) && !room.isMemberUploadAllowed()) {
			throw ClassroomErrors.forbidden("이 학급은 방장만 올릴 수 있습니다.");
		}
		QuestionSet set = setRepository.findById(req.setId()).filter(s -> s.isOwner(userId))
				.orElseThrow(() -> ClassroomErrors.notFound("내가 만든 문제 세트만 올릴 수 있습니다."));
		if (classroomSetRepository.existsByClassroomIdAndSetId(classroomId, set.getId())) {
			throw ClassroomErrors.conflict("이미 올린 문제 세트입니다.");
		}
		// 비공개 세트는 학급 친구들이 볼 수 있도록 우리 학급 공개로 바꾼다
		if (set.getVisibility() == Visibility.PRIVATE && !set.isClassroomOnly()) {
			set.applyClassroomOnly(true);
		}
		ClassroomSet shared = new ClassroomSet(classroomId, set.getId(), Instant.now());
		String term = req.examTerm() == null || req.examTerm().isBlank() ? null : req.examTerm().strip();
		shared.describe(req.kind() == null ? "FRIEND" : req.kind(), term, userId);
		classroomSetRepository.save(shared);
	}

	@Transactional(readOnly = true)
	public List<RoomMember> members(Long userId, Long classroomId) {
		Classroom room = joinedRoom(userId, classroomId);
		List<Long> ids = memberRepository.memberIds(classroomId);
		Map<Long, String> nicknames = nicknames(ids);
		List<QuestionSet> made = setRepository.findByOwnerIdInAndReviewSetFalseAndStatus(ids, SetStatus.PUBLISHED);
		Map<Long, Long> setCounts = made.stream()
				.collect(Collectors.groupingBy(QuestionSet::getOwnerId, Collectors.counting()));
		Map<Long, Long> examCounts = classroomSetRepository.findByClassroomIdOrderBySharedAtDesc(classroomId).stream()
				.filter(s -> s.getKind().equals("EXAM") && s.getUploaderId() != null)
				.collect(Collectors.groupingBy(ClassroomSet::getUploaderId, Collectors.counting()));
		Map<Long, Long> solved = attemptRepository.countDoneByUsers(ids).stream()
				.collect(Collectors.toMap(r -> (Long) r[0], r -> (Long) r[1]));

		Instant weekStart = weekStart(0);
		Long top = made.stream().filter(s -> !s.getCreatedAt().isBefore(weekStart))
				.collect(Collectors.groupingBy(QuestionSet::getOwnerId, Collectors.counting())).entrySet().stream()
				.max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);

		return ids.stream()
				.map(id -> new RoomMember(id, nicknames.get(id), room.isOwner(id),
						setCounts.getOrDefault(id, 0L).intValue(), examCounts.getOrDefault(id, 0L).intValue(),
						solved.getOrDefault(id, 0L).intValue(), id.equals(top)))
				.sorted(Comparator.comparing(RoomMember::owner).reversed())
				.toList();
	}

	@Transactional(readOnly = true)
	public List<FeedItem> feed(Long userId, Long classroomId) {
		joinedRoom(userId, classroomId);
		Instant since = Instant.now().minus(NEWS_DAYS, ChronoUnit.DAYS);
		List<RoomSet> all = sets(userId, classroomId, null);
		List<FeedItem> items = new ArrayList<>();

		List<RoomSet> exams = all.stream().filter(s -> s.kind().equals("EXAM") && s.sharedAt().isAfter(since)).toList();
		if (!exams.isEmpty()) {
			RoomSet latest = exams.get(0);
			items.add(new FeedItem("EXAMS", latest.sharedAt(), latest.setId(), null,
					latest.examTerm() == null ? latest.title() : latest.examTerm(), latest.subject(), exams.size(),
					null, null));
		}
		all.stream().filter(s -> s.kind().equals("FRIEND") && s.ready() && s.sharedAt().isAfter(since))
				.forEach(s -> items.add(new FeedItem("FRIEND_SET", s.sharedAt(), s.setId(), s.uploaderNickname(),
						s.title(), s.subject(), s.solverCount(), null, null)));

		List<Long> setIds = all.stream().map(RoomSet::setId).toList();
		if (!setIds.isEmpty()) {
			List<Attempt> attempts = attemptRepository.findBySetsAndUsers(setIds,
					memberRepository.memberIds(classroomId));
			Integer thisWeek = average(between(attempts, weekStart(0), Instant.now().plusSeconds(60)));
			Integer lastWeek = average(between(attempts, weekStart(1), weekStart(0)));
			if (thisWeek != null) {
				items.add(new FeedItem("WEEKLY_AVERAGE", null, null, null, null, null, null, thisWeek,
						lastWeek == null ? null : thisWeek - lastWeek));
			}
		}
		return items;
	}

	@Transactional
	public void writeNotice(Long userId, Long classroomId, String content) {
		ownedRoom(userId, classroomId);
		noticeRepository.save(new ClassroomNotice(classroomId, content.strip()));
	}

	@Transactional
	public void createAssignment(Long userId, Long classroomId, AssignmentRequest req) {
		ownedRoom(userId, classroomId);
		if (req.setId() != null && !classroomSetRepository.existsByClassroomIdAndSetId(classroomId, req.setId())) {
			throw ClassroomErrors.notFound("학급에 올라온 문제만 과제로 낼 수 있습니다.");
		}
		ClassroomAssignment assignment = new ClassroomAssignment(classroomId, req.title().strip(),
				req.dueDate().atTime(23, 59).atZone(ZONE).toInstant());
		assignment.assign(req.setId());
		assignmentRepository.save(assignment);
	}

	/** 방장만 코드를 새로 만들 수 있다. */
	@Transactional
	public RoomDetail renewCode(Long userId, Long classroomId) {
		ownedRoom(userId, classroomId).renewJoinCode(joinCodes.next(), joinCodes.expiry());
		return detail(userId, classroomId);
	}

	@Transactional
	public void invite(Long userId, Long classroomId, String email) {
		joinedRoom(userId, classroomId);
		User invitee = userRepository.findByEmail(email.strip())
				.orElseThrow(() -> ClassroomErrors.notFound("가입하지 않은 이메일입니다."));
		if (memberRepository.existsByClassroomIdAndUserId(classroomId, invitee.getId())) {
			throw ClassroomErrors.conflict("이미 참여 중인 친구입니다.");
		}
		if (!inviteRepository.existsByClassroomIdAndInviteeIdAndStatus(classroomId, invitee.getId(),
				InviteStatus.PENDING)) {
			inviteRepository.save(new ClassroomInvite(classroomId, userId, invitee.getId()));
		}
	}

	/** 참여 전에 코드로 학급을 미리 본다. */
	@Transactional(readOnly = true)
	public InvitePreview preview(Long userId, String code) {
		Classroom room = joinCodes.find(code);
		List<ClassroomSet> shared = classroomSetRepository.findByClassroomIdOrderBySharedAtDesc(room.getId());
		int exams = (int) shared.stream().filter(s -> s.getKind().equals("EXAM")).count();
		String subjects = room.getSubjects() == null || room.getSubjects().isBlank() ? room.getSubject()
				: room.getSubjects();
		return new InvitePreview(room.getId(), room.getName(), room.getSchool(), room.getGrade(),
				List.of(subjects.split(",")), nickname(room.getOwnerId()),
				memberRepository.memberIds(room.getId()).size(), exams, shared.size() - exams,
				memberRepository.existsByClassroomIdAndUserId(room.getId(), userId));
	}

	// --- 공통 ---

	private Classroom joinedRoom(Long userId, Long classroomId) {
		if (!memberRepository.existsByClassroomIdAndUserId(classroomId, userId)) {
			throw ClassroomErrors.notFound("학급을 찾을 수 없습니다.");
		}
		return classroomRepository.findById(classroomId)
				.orElseThrow(() -> ClassroomErrors.notFound("학급을 찾을 수 없습니다."));
	}

	private Classroom ownedRoom(Long userId, Long classroomId) {
		Classroom room = joinedRoom(userId, classroomId);
		if (!room.isOwner(userId)) {
			throw ClassroomErrors.forbidden("방장만 할 수 있습니다.");
		}
		return room;
	}

	private String nickname(Long userId) {
		return userRepository.findById(userId).map(User::getNickname).orElse("알 수 없음");
	}

	private Map<Long, String> nicknames(List<Long> ids) {
		return userRepository.findAllById(ids.stream().distinct().toList()).stream()
				.collect(Collectors.toMap(User::getId, User::getNickname));
	}

	private static Long uploader(ClassroomSet shared, Map<Long, QuestionSet> sets) {
		if (shared.getUploaderId() != null) {
			return shared.getUploaderId();
		}
		QuestionSet set = sets.get(shared.getSetId());
		return set == null ? 0L : set.getOwnerId();
	}

	private static int dday(LocalDate today, Instant due) {
		return (int) ChronoUnit.DAYS.between(today, due.atZone(ZONE).toLocalDate());
	}

	/** 이번 주 월요일 0시에서 weeksAgo주 전 */
	private static Instant weekStart(int weeksAgo) {
		return LocalDate.now(ZONE).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(weeksAgo)
				.atStartOfDay(ZONE).toInstant();
	}

	private static List<Attempt> between(List<Attempt> attempts, Instant from, Instant to) {
		return attempts.stream().filter(a -> a.getFinishedAt() != null && !a.getFinishedAt().isBefore(from)
				&& a.getFinishedAt().isBefore(to)).toList();
	}

	private static Integer average(List<Attempt> attempts) {
		var average = attempts.stream().filter(a -> a.getStatus() == AttemptStatus.DONE && a.getTotal() > 0)
				.mapToDouble(a -> a.getScore() * 100.0 / a.getTotal()).average();
		return average.isPresent() ? (int) Math.round(average.getAsDouble()) : null;
	}
}
