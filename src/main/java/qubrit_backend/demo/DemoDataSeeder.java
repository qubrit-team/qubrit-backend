package qubrit_backend.demo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import qubrit_backend.ai.Difficulty;
import qubrit_backend.auth.domain.User;
import qubrit_backend.auth.domain.UserRepository;
import qubrit_backend.classroom.ClassroomRoomService;
import qubrit_backend.classroom.ClassroomService;
import qubrit_backend.classroom.domain.Classroom;
import qubrit_backend.classroom.domain.ClassroomMember;
import qubrit_backend.classroom.domain.ClassroomMemberRepository;
import qubrit_backend.classroom.domain.ClassroomRepository;
import qubrit_backend.classroom.dto.ClassroomRequest;
import qubrit_backend.classroom.dto.ShareRequest;
import qubrit_backend.comment.CommentDto;
import qubrit_backend.comment.CommentRequest;
import qubrit_backend.comment.CommentService;
import qubrit_backend.comment.CommentType;
import qubrit_backend.quiz.QuestionSetService;
import qubrit_backend.review.QualityService;
import qubrit_backend.review.QuestionReview;
import qubrit_backend.review.QuestionReviewRepository;
import qubrit_backend.review.QuestionVote;
import qubrit_backend.review.QuestionVoteRepository;
import qubrit_backend.review.ReviewVerdict;
import qubrit_backend.review.VoteReason;
import qubrit_backend.review.VoteType;
import qubrit_backend.quiz.SetMetricsService;
import qubrit_backend.quiz.domain.Attempt;
import qubrit_backend.quiz.domain.AttemptAnswer;
import qubrit_backend.quiz.domain.AttemptAnswerRepository;
import qubrit_backend.quiz.domain.AttemptRepository;
import qubrit_backend.quiz.domain.Question;
import qubrit_backend.quiz.domain.QuestionChoice;
import qubrit_backend.quiz.domain.QuestionRepository;
import qubrit_backend.quiz.domain.QuestionSet;
import qubrit_backend.quiz.domain.QuestionSetRepository;
import qubrit_backend.quiz.domain.QuestionType;
import qubrit_backend.quiz.domain.Visibility;
import qubrit_backend.quiz.domain.WrongNote;
import qubrit_backend.quiz.domain.WrongNoteRepository;
import qubrit_backend.quiz.dto.ChoiceRequest;
import qubrit_backend.quiz.dto.QuestionRequest;
import qubrit_backend.quiz.dto.SetDetail;
import qubrit_backend.quiz.dto.SetRequest;
import qubrit_backend.schedule.ExamSchedule;
import qubrit_backend.schedule.ExamScheduleRepository;
import qubrit_backend.subject.Subject;
import qubrit_backend.subject.SubjectRepository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * 시연용 데이터. qubrit.demo-data.enabled=true 로 켰을 때, 시연 계정이 아직 없으면 한 번만 넣는다.
 * 가입·학급·문제·풀이·코멘트는 실제 서비스 로직을 그대로 거쳐 만들고, 통계도 같이 갱신한다.
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

	private static final String SCHOOL = "미림마이스터고등학교";
	private static final String DEPARTMENT = "소프트웨어과";
	private static final int GRADE = 2;
	private static final int CLASS_NO = 2;
	private static final String CLASSROOM_NAME = "미림마고 소프트웨어과 2-2";
	private static final List<String> CLASSROOM_NAMES = List.of("미림마고 소프트웨어과 2-2", "미림마고 소프트웨어과 2-1");
	private static final String EXAM_TERM = "2026 2학기 기말고사";
	private static final LocalDate EXAM_DATE = LocalDate.of(2026, 12, 22);
	private static final List<String> SUBJECTS = List.of("영어", "자료구조", "통합사회");
	private static final List<String> LEGACY_NICKNAMES = List.of("천재감자", "김하진");
	private static final String NEW_NICKNAME = "김하진";

	private record Person(String nickname, String email, String password, double ability) {
	}

	private static final Person TEACHER = new Person("김하나", "gksk@e-mirim.hs.kr", "gksk1234@@", 0.95);
	private static final List<Person> STUDENTS = List.of(
			new Person("이서준", "tjwns@e-mirim.hs.kr", "tjwns1234@@", 0.88),
			new Person("박지민", "wlals@e-mirim.hs.kr", "wlals1234@@", 0.62),
			new Person("최수아", "tndk@e-mirim.hs.kr", "tndk1234@@", 0.76),
			new Person("정도윤", "ehbds@e-mirim.hs.kr", "ehdbS1234@@", 0.50),
			new Person("강하음", "gkdma@e-mirim.hs.kr", "gkdma1234@@", 0.82),
			new Person("조민재", "alswo@e-mirim.hs.kr", "alswo1234@@", 0.68),
			new Person("윤서연", "tjdus@e-mirim.hs.kr", "tjdus1234@@", 0.57));

	private static final Map<String, List<String>> TITLES = Map.of(
			"영어", List.of("World Englishes 지문 핵심 체크", "영어 기말 독해 빈출 포인트", "기차역 지문 세부 내용 문제",
					"영어 지문 내용 일치 연습", "각 나라 영어 특징 총정리", "영어 기말 대비 실전 문제"),
			"자료구조", List.of("트리 용어·성질 한 번에 정리", "이진 트리 배열 인덱스 계산 연습", "그래프와 탐색 알고리즘 점검",
					"자료구조 기말 빈출 문제", "트리 운행과 신장 트리 문제", "자료구조 개념 확인 퀴즈"),
			"통합사회", List.of("정의의 의미와 공리주의 정리", "롤스 vs 노직 비교 문제", "분배적·교정적 정의 핵심 정리",
					"통합사회 기말 정의와 불평등", "사회 불평등 현상 점검", "통합사회 기말 실전 문제"));

	private static final Map<String, List<String>> TEACHER_TITLES = Map.of(
			"영어", List.of("[선생님] 영어 기말고사 대비 총정리"),
			"자료구조", List.of("[선생님] 자료구조 기말고사 대비 총정리"),
			"통합사회", List.of("[선생님] 통합사회 기말고사 대비 총정리"));

	private static final Map<String, String> CATEGORY = Map.of("영어", "독해 > 지문 내용 이해", "자료구조", "비선형 구조 > 트리·그래프",
			"통합사회", "정의와 불평등");

	private static final Map<String, List<String>> TAGS = Map.of(
			"영어", List.of("영어", "독해", "기말고사"),
			"자료구조", List.of("자료구조", "트리", "그래프"),
			"통합사회", List.of("통합사회", "정의", "기말고사"));

	private static final Map<String, List<String>> COMMENTS = Map.of(
			"영어", List.of("지문에서 헷갈리던 부분을 딱 짚어줘서 좋았어요!", "단어 뜻 묻는 문제가 시험이랑 비슷해서 도움 됐어요.", "해설 덕분에 지문 다시 읽어보게 됐어요 감사합니다.",
					"기차역 지문은 숫자 정보를 많이 물어봐서 이 세트가 유용하네요."),
			"자료구조", List.of("배열 인덱스 계산 문제가 시험 대비로 딱이에요!", "트리 용어 정리가 깔끔해서 복습하기 좋았어요.", "그래프 탐색 문제 덕분에 DFS, BFS 차이가 정리됐어요.",
					"해설이 짧고 명확해서 좋았어요."),
			"통합사회", List.of("롤스랑 노직 비교가 헷갈렸는데 이 문제로 정리됐어요.", "공리주의 한계 문제는 서술형으로도 나올 것 같아요.", "분배 기준 장단점 외우기 좋았어요!",
					"교정적 정의 문제 덕분에 응보와 예방이 구분됐어요."));

	private static final List<String> QUESTIONS = List.of("이 문제 해설이 조금 어려워요. 한 번만 더 설명해 줄 수 있어요?", "정답 근거가 어느 부분인지 알려줄 수 있나요?",
			"비슷한 유형이 시험에 나올까요?");
	private static final List<String> ERRORS = List.of("보기 표현이 조금 애매한 것 같아요. 한번 확인해 주세요!");
	private static final List<String> AI_ISSUES = List.of("정답과 비슷한 오답 보기가 있어 헷갈릴 수 있어요.", "문제 표현이 조금 모호해요. 조건을 더 분명히 써 주세요.",
			"해설이 정답의 근거를 충분히 설명하지 않아요.", "단답형 정답으로 인정할 표기가 여러 개일 수 있어요.");

	private static final List<String> REPLIES = List.of("해설을 조금 더 풀어서 적어뒀어요. 다시 한 번 풀어보세요!", "필기 정리 부분을 보면 바로 나와 있어요. 같이 확인해 봐요.",
			"확인해 볼게요, 알려줘서 고마워요!");

	private record BankQuestion(int level, String type, String content, String answer, List<String> wrong,
			String explanation, String concept, String passage) {
	}

	private record Plan(Long setId, String subject, Long ownerId, List<Long> questionIds) {
	}

	private final Map<String, Integer> levels = new HashMap<>();
	private final boolean enabled;
	private final String myEmail;
	private final JsonMapper mapper;
	private final JdbcTemplate jdbc;
	private final TransactionTemplate tx;
	private final PasswordEncoder passwordEncoder;
	private final UserRepository userRepository;
	private final SubjectRepository subjectRepository;
	private final ClassroomService classroomService;
	private final ClassroomRoomService roomService;
	private final ClassroomRepository classroomRepository;
	private final ClassroomMemberRepository memberRepository;
	private final ExamScheduleRepository scheduleRepository;
	private final QuestionSetService setService;
	private final QuestionSetRepository setRepository;
	private final AttemptRepository attemptRepository;
	private final AttemptAnswerRepository answerRepository;
	private final WrongNoteRepository wrongNoteRepository;
	private final SetMetricsService metrics;
	private final CommentService commentService;
	private final QuestionRepository questionRepository;
	private final QuestionVoteRepository voteRepository;
	private final QuestionReviewRepository reviewRepository;
	private final QualityService quality;

	public DemoDataSeeder(@Value("${qubrit.demo-data.enabled:false}") boolean enabled,
			@Value("${qubrit.demo-data.my-email:}") String myEmail, JsonMapper mapper,
			JdbcTemplate jdbc, TransactionTemplate tx, PasswordEncoder passwordEncoder, UserRepository userRepository,
			SubjectRepository subjectRepository, ClassroomService classroomService, ClassroomRoomService roomService,
			ClassroomRepository classroomRepository, ClassroomMemberRepository memberRepository,
			ExamScheduleRepository scheduleRepository, QuestionSetService setService,
			QuestionSetRepository setRepository, AttemptRepository attemptRepository,
			AttemptAnswerRepository answerRepository, WrongNoteRepository wrongNoteRepository,
			SetMetricsService metrics, CommentService commentService, QuestionRepository questionRepository,
			QuestionVoteRepository voteRepository, QuestionReviewRepository reviewRepository, QualityService quality) {
		this.enabled = enabled;
		this.myEmail = myEmail == null ? "" : myEmail.trim();
		this.mapper = mapper;
		this.jdbc = jdbc;
		this.tx = tx;
		this.passwordEncoder = passwordEncoder;
		this.userRepository = userRepository;
		this.subjectRepository = subjectRepository;
		this.classroomService = classroomService;
		this.roomService = roomService;
		this.classroomRepository = classroomRepository;
		this.memberRepository = memberRepository;
		this.scheduleRepository = scheduleRepository;
		this.setService = setService;
		this.setRepository = setRepository;
		this.attemptRepository = attemptRepository;
		this.answerRepository = answerRepository;
		this.wrongNoteRepository = wrongNoteRepository;
		this.metrics = metrics;
		this.commentService = commentService;
		this.questionRepository = questionRepository;
		this.voteRepository = voteRepository;
		this.reviewRepository = reviewRepository;
		this.quality = quality;
	}

	@Override
	public void run(ApplicationArguments args) throws Exception {
		if (!enabled) {
			return;
		}
		Map<String, List<BankQuestion>> bank = mapper.readValue(
				new ClassPathResource("demo/questions.json").getInputStream(),
				new TypeReference<Map<String, List<BankQuestion>>>() {
				});
		bank.values().forEach(list -> list.forEach(b -> levels.put(b.content(), b.level())));
		Random rng = new Random(20261222L);

		ensureSubjects();
		applyCorrections();
		User teacher = ensureUser(TEACHER, false);
		List<User> students = new ArrayList<>();
		for (Person p : STUDENTS) {
			students.add(ensureUser(p, true));
		}
		List<User> legacy = renameLegacyUsers();
		List<User> members = new ArrayList<>(students);
		members.addAll(legacy);

		Long roomId = ensureClassroom(teacher, members);

		if (countSetsOf(teacher, students) == 0) {
			List<Plan> plans = new ArrayList<>();
			plans.addAll(createStudentSets(students, roomId, bank, rng));
			plans.addAll(createTeacherSets(teacher, roomId, bank, rng));
			simulateAttempts(students, plans, rng);
			addComments(teacher, students, plans, rng);
			roomService.writeNotice(teacher.getId(), roomId, "12월 22일 기말고사 대비 문제를 올려뒀어요. 영어, 자료구조, 통합사회 모두 꼭 풀어보세요!");
			roomService.writeNotice(teacher.getId(), roomId, "친구들이 만든 문제에 코멘트와 좋아요도 남겨 주세요.");
			log.info("시연 데이터: 문제 세트 {}개와 풀이, 코멘트를 넣었습니다.", plans.size());
		} else {
			log.info("시연 데이터: 문제 세트가 이미 있어 문제, 풀이, 코멘트는 건너뜁니다.");
		}

		seedTrust(teacher, students);

		List<User> everyone = new ArrayList<>(members);
		everyone.add(teacher);
		ensureSchedules(everyone);

		log.info("시연 데이터 점검을 마쳤습니다. 학급 {} (선생님 {}), 학급 인원 {}명, 이름을 바꾼 기존 계정 {}개", roomId, teacher.getNickname(),
				memberRepository.memberIds(roomId).size(), legacy.size());
	}

	/** 먼저 들어간 시연 데이터가 2-1반, 예전 이메일로 만들어졌다면 지금 기준으로 고친다. 이미 맞으면 아무것도 바꾸지 않는다. */
	private void applyCorrections() {
		jdbc.update("update users set email = ? where email = ?", "ehbds@e-mirim.hs.kr", "ehdbS@e-mirim.hs.kr");
		jdbc.update("update users set class_no = ? where class_no is not null and school = ? and department = ? and email like '%@e-mirim.hs.kr'",
				CLASS_NO, SCHOOL, DEPARTMENT);
		jdbc.update("update users set class_no = ? where nickname = ? and school = ?", CLASS_NO, NEW_NICKNAME, SCHOOL);
		jdbc.update("update classrooms set name = ?, class_no = ? where name = ?", "미림마고 소프트웨어과 2-2", CLASS_NO,
				"미림마고 소프트웨어과 2-1");
	}

	private void ensureSubjects() {
		for (String name : SUBJECTS) {
			if (subjectRepository.findByName(name).isEmpty()) {
				subjectRepository.save(new Subject(name, (int) subjectRepository.count()));
			}
		}
	}

	private User createUser(Person p, boolean student) {
		User user = new User(p.email(), passwordEncoder.encode(p.password()), p.nickname(), SUBJECTS);
		user.onboard(SCHOOL, SUBJECTS);
		user.changeAffiliation(DEPARTMENT, student ? GRADE : null, student ? CLASS_NO : null);
		return userRepository.save(user);
	}

	private static boolean isLegacyName(String nickname) {
		if (nickname == null) {
			return false;
		}
		String n = java.text.Normalizer.normalize(nickname, java.text.Normalizer.Form.NFC).replaceAll("\\s+", "");
		return n.contains("천재감자") || n.equals(NEW_NICKNAME);
	}

	private User ensureUser(Person p, boolean student) {
		return userRepository.findByEmail(p.email()).orElseGet(() -> createUser(p, student));
	}

	/** "천재감자"(이미 바꿨다면 "김하진") 계정을 모두 찾아 이름을 바꾸고 같은 학교·학과·반으로 맞춘다. */
	private List<User> renameLegacyUsers() {
		Set<String> seedEmails = new HashSet<>();
		seedEmails.add(TEACHER.email().toLowerCase());
		STUDENTS.forEach(p -> seedEmails.add(p.email().toLowerCase()));
		List<User> others = userRepository.findAll().stream().filter(u -> !seedEmails.contains(u.getEmail().toLowerCase())).toList();
		List<User> found = others.stream().filter(u -> isLegacyName(u.getNickname()) || u.getEmail().equalsIgnoreCase(myEmail))
				.toList();
		if (found.isEmpty()) {
			log.warn("시연 데이터: '천재감자' 계정을 찾지 못했습니다. 시연 계정이 아닌 기존 계정은 {}개입니다.", others.size());
			others.stream().limit(30).forEach(u -> log.warn("  기존 계정: id={}, 이메일={}, 닉네임=[{}]", u.getId(), u.getEmail(), u.getNickname()));
		}
		List<User> result = new ArrayList<>();
		for (User user : found) {
			jdbc.update("update users set nickname = ? where id = ?", NEW_NICKNAME, user.getId());
			User saved = userRepository.findById(user.getId()).orElseThrow();
			saved.onboard(SCHOOL, new ArrayList<>(saved.getSubjects()));
			saved.changeAffiliation(DEPARTMENT, GRADE, CLASS_NO);
			result.add(userRepository.save(saved));
		}
		return result;
	}

	/** 선생님이 연 2-2반을 찾고(없으면 만들고), 소유자를 선생님으로 맞춘 뒤 모두를 멤버로 넣는다. */
	private Long ensureClassroom(User teacher, List<User> members) {
		Classroom existing = classroomRepository.findAll().stream()
				.filter(c -> CLASSROOM_NAMES.contains(c.getName())).findFirst().orElse(null);
		Long roomId;
		if (existing == null) {
			roomId = classroomService.create(teacher.getId(), new ClassroomRequest(CLASSROOM_NAME, null, SCHOOL, GRADE,
					CLASS_NO, SUBJECTS, "CODE", true)).id();
		} else {
			roomId = existing.getId();
			jdbc.update("update classrooms set owner_id = ?, name = ?, grade = ?, class_no = ?, school = ? where id = ?",
					teacher.getId(), CLASSROOM_NAME, GRADE, CLASS_NO, SCHOOL, roomId);
		}
		Classroom room = classroomRepository.findById(roomId).orElseThrow();
		List<User> all = new ArrayList<>(members);
		all.add(teacher);
		for (User m : all) {
			if (!memberRepository.existsByClassroomIdAndUserId(roomId, m.getId())) {
				memberRepository.save(new ClassroomMember(room, m.getId()));
			}
		}
		return roomId;
	}

	private int countSetsOf(User teacher, List<User> students) {
		List<Long> ids = new ArrayList<>();
		ids.add(teacher.getId());
		students.forEach(u -> ids.add(u.getId()));
		int total = 0;
		for (Long id : ids) {
			Integer n = jdbc.queryForObject("select count(*) from question_sets where owner_id = ?", Integer.class, id);
			total += n == null ? 0 : n;
		}
		return total;
	}

	/** 기말고사가 없는 사람은 기존 시험 일정을 모두 지우고 12월 22일 기말고사 하나만 넣는다. */
	private void ensureSchedules(List<User> users) {
		for (User u : users) {
			Integer has = jdbc.queryForObject("select count(*) from exam_schedules where user_id = ? and title = ? and exam_date = ?",
					Integer.class, u.getId(), "기말고사", java.sql.Date.valueOf(EXAM_DATE));
			if (has != null && has > 0) {
				continue;
			}
			jdbc.update("delete from exam_schedules where user_id = ?", u.getId());
			scheduleRepository.save(new ExamSchedule(u.getId(), "기말고사", EXAM_DATE, null));
		}
	}

	private List<Plan> createStudentSets(List<User> students, Long roomId, Map<String, List<BankQuestion>> bank,
			Random rng) {
		List<Plan> plans = new ArrayList<>();
		Map<String, Integer> used = new HashMap<>();
		for (int i = 0; i < students.size(); i++) {
			User owner = students.get(i);
			int sets = i % 2 == 0 ? 3 : 2;
			for (int k = 0; k < sets; k++) {
				String subject = SUBJECTS.get((i + k) % SUBJECTS.size());
				Difficulty difficulty = Difficulty.values()[(i * 2 + k) % 3];
				int count = 5 + rng.nextInt(10);
				int n = used.merge(subject, 1, Integer::sum) - 1;
				List<String> titles = TITLES.get(subject);
				String title = titles.get(n % titles.size());
				String description = owner.getNickname() + "이(가) 필기와 지문을 보고 직접 만든 " + count + "문제예요. 난이도는 "
						+ label(difficulty) + " 정도예요.";
				boolean classroomOnly = (i + k) % 3 == 0;
				plans.add(createSet(owner, subject, title, description, difficulty, count, classroomOnly, bank, rng,
						roomId, "FRIEND", null));
			}
		}
		return plans;
	}

	private List<Plan> createTeacherSets(User teacher, Long roomId, Map<String, List<BankQuestion>> bank, Random rng) {
		List<Plan> plans = new ArrayList<>();
		for (String subject : SUBJECTS) {
			plans.add(createSet(teacher, subject, TEACHER_TITLES.get(subject).get(0),
					"기말고사 범위를 정리한 선생님 문제입니다. 시험 전에 꼭 풀어보세요.", Difficulty.MEDIUM, 18, true, bank, rng, roomId, "EXAM",
					EXAM_TERM));
		}
		return plans;
	}

	private Plan createSet(User owner, String subject, String title, String description, Difficulty difficulty,
			int count, boolean classroomOnly, Map<String, List<BankQuestion>> bank, Random rng, Long roomId,
			String kind, String examTerm) {
		List<BankQuestion> picked = pick(bank.get(subject), difficulty, count, rng);
		List<QuestionRequest> questions = new ArrayList<>();
		for (BankQuestion b : picked) {
			questions.add(toRequest(b, rng));
		}
		List<String> tags = TAGS.get(subject);
		SetDetail created = setService.create(owner.getId(),
				new SetRequest(title, description, subject, Visibility.PUBLIC, questions, classroomOnly,
						CATEGORY.get(subject), tags.subList(0, 2 + rng.nextInt(2)), DEPARTMENT, GRADE, difficulty));
		Long setId = created.info().id();
		roomService.share(owner.getId(), roomId, new ShareRequest(setId, kind, examTerm));
		List<Long> questionIds = created.questions().stream().map(q -> q.id()).toList();
		return new Plan(setId, subject, owner.getId(), questionIds);
	}

	/** 난이도에 가까운 문제를 우선해서 고르되, 매번 조금씩 다르게 섞는다. */
	private List<BankQuestion> pick(List<BankQuestion> all, Difficulty difficulty, int count, Random rng) {
		double target = switch (difficulty) {
			case EASY -> 1.3;
			case MEDIUM -> 2.0;
			case HARD -> 2.7;
		};
		Map<BankQuestion, Double> score = new HashMap<>();
		for (BankQuestion b : all) {
			score.put(b, Math.abs(b.level() - target) + rng.nextDouble() * 1.4);
		}
		List<BankQuestion> sorted = new ArrayList<>(all);
		sorted.sort(Comparator.comparingDouble(score::get));
		List<BankQuestion> chosen = new ArrayList<>(sorted.subList(0, Math.min(count, sorted.size())));
		chosen.sort(Comparator.comparingInt(all::indexOf));
		return chosen;
	}

	private QuestionRequest toRequest(BankQuestion b, Random rng) {
		if (b.type().equals("SHORT")) {
			return new QuestionRequest(QuestionType.SHORT, b.content(), b.passage(), b.explanation(), b.answer(), null,
					null, b.concept());
		}
		List<ChoiceRequest> choices = new ArrayList<>();
		choices.add(new ChoiceRequest(b.answer(), true));
		for (String w : b.wrong()) {
			choices.add(new ChoiceRequest(w, false));
		}
		Collections.shuffle(choices, rng);
		return new QuestionRequest(QuestionType.MCQ, b.content(), b.passage(), b.explanation(), null, choices, null,
				b.concept());
	}

	/** 학생마다 실력과 성향이 달라서, 같은 세트도 점수가 다르게 나온다. */
	private void simulateAttempts(List<User> students, List<Plan> plans, Random rng) {
		for (int i = 0; i < students.size(); i++) {
			User student = students.get(i);
			double ability = STUDENTS.get(i).ability();
			for (Plan plan : plans) {
				if (plan.ownerId().equals(student.getId()) || rng.nextDouble() > 0.4 + 0.45 * ability) {
					continue;
				}
				boolean unfinished = rng.nextDouble() < 0.12;
				tx.executeWithoutResult(status -> solve(student.getId(), plan.setId(), ability, unfinished, rng));
			}
		}
		for (Plan plan : plans) {
			metrics.refresh(plan.setId());
		}
	}

	private void solve(Long userId, Long setId, double ability, boolean unfinished, Random rng) {
		QuestionSet set = setRepository.findById(setId).orElseThrow();
		Attempt attempt = attemptRepository.save(new Attempt(userId, set));
		List<Question> questions = new ArrayList<>(set.visibleQuestions());
		int answered = unfinished ? Math.max(1, (int) (questions.size() * (0.3 + 0.4 * rng.nextDouble())))
				: questions.size();
		int score = 0;
		for (int n = 0; n < answered; n++) {
			Question q = questions.get(n);
			double p = ability + (2 - levelOf(q)) * 0.08 + (rng.nextDouble() - 0.5) * 0.2;
			boolean correct = rng.nextDouble() < Math.min(0.97, Math.max(0.08, p));
			AttemptAnswer answer = answerOf(attempt, q, correct, rng);
			answerRepository.save(answer);
			updateWrongNote(userId, q, correct);
			if (correct) {
				score++;
			}
		}
		if (!unfinished) {
			attempt.finish(score);
		}
	}

	private int levelOf(Question q) {
		return levels.getOrDefault(q.getContent(), 2);
	}

	private AttemptAnswer answerOf(Attempt attempt, Question q, boolean correct, Random rng) {
		if (q.getType() == QuestionType.SHORT) {
			String text = correct ? q.getAnswerText() : "잘 모르겠어요";
			return new AttemptAnswer(attempt, q, null, text, correct, null);
		}
		List<QuestionChoice> choices = q.getChoices();
		QuestionChoice picked;
		if (correct) {
			picked = choices.stream().filter(QuestionChoice::isCorrect).findFirst().orElseThrow();
		} else {
			List<QuestionChoice> wrong = choices.stream().filter(c -> !c.isCorrect()).toList();
			picked = wrong.get(rng.nextInt(wrong.size()));
		}
		return new AttemptAnswer(attempt, q, picked.getId(), null, correct, null);
	}

	private void updateWrongNote(Long userId, Question q, boolean correct) {
		var note = wrongNoteRepository.findByUserIdAndQuestionId(userId, q.getId());
		if (correct) {
			note.ifPresent(WrongNote::markResolved);
		} else {
			WrongNote n = note.orElseGet(() -> new WrongNote(userId, q));
			n.markWrong();
			wrongNoteRepository.save(n);
		}
	}

	private void addComments(User teacher, List<User> students, List<Plan> plans, Random rng) {
		List<User> everyone = new ArrayList<>(students);
		everyone.add(teacher);
		for (Plan plan : plans) {
			int count = rng.nextInt(4);
			for (int n = 0; n < count; n++) {
				User author = pickOther(everyone, plan.ownerId(), rng);
				double roll = rng.nextDouble();
				CommentType type = roll < 0.18 ? CommentType.QUESTION : roll < 0.24 ? CommentType.ERROR : CommentType.GENERAL;
				String text = switch (type) {
					case QUESTION -> pickText(QUESTIONS, rng);
					case ERROR -> pickText(ERRORS, rng);
					default -> pickText(COMMENTS.get(plan.subject()), rng);
				};
				CommentDto created = commentService.create(author.getId(), plan.setId(),
						new CommentRequest(text, type, null));
				if (type != CommentType.GENERAL) {
					commentService.create(plan.ownerId(), plan.setId(),
							new CommentRequest(pickText(REPLIES, rng), CommentType.GENERAL, created.id()));
				}
				likeComment(created.id(), author.getId(), everyone, rng);
			}
		}
	}

	private void likeComment(Long commentId, Long authorId, List<User> everyone, Random rng) {
		Set<Long> likers = new HashSet<>();
		int likes = rng.nextInt(6);
		for (int n = 0; n < likes; n++) {
			User u = pickOther(everyone, authorId, rng);
			if (likers.add(u.getId())) {
				commentService.toggleLike(u.getId(), commentId);
			}
		}
	}

	/**
	 * 신뢰도(문항 좋아요·신고)와 AI 검증 결과를 넣는다. 풀이한 학생이 푼 문제에만 평가하고,
	 * 평가가 이미 있으면 건너뛴다. 세트마다 품질이 달라서 신뢰도가 고르게 퍼진다.
	 */
	private void seedTrust(User teacher, List<User> students) {
		Integer votes = jdbc.queryForObject("select count(*) from question_votes", Integer.class);
		Integer reviews = jdbc.queryForObject("select count(*) from question_reviews", Integer.class);
		if ((votes != null && votes > 0) || (reviews != null && reviews > 0)) {
			log.info("시연 데이터: 신뢰도 평가가 이미 있어 건너뜁니다.");
			return;
		}
		Random rng = new Random(77L);
		Map<Long, Double> upRate = new HashMap<>();
		Set<Long> teacherSetIds = new HashSet<>();
		List<Long> ownerIds = new ArrayList<>();
		ownerIds.add(teacher.getId());
		students.forEach(u -> ownerIds.add(u.getId()));
		for (Long ownerId : ownerIds) {
			for (Long setId : jdbc.queryForList("select id from question_sets where owner_id = ? order by id", Long.class, ownerId)) {
				boolean byTeacher = ownerId.equals(teacher.getId());
				if (byTeacher) {
					teacherSetIds.add(setId);
				}
				upRate.put(setId, byTeacher ? 0.96 : 0.55 + rng.nextDouble() * 0.38);
			}
		}

		List<Map<String, Object>> solved = jdbc.queryForList(
				"select a.user_id, a.set_id, aa.question_id, aa.is_correct from attempt_answers aa "
						+ "join attempts a on a.id = aa.attempt_id join question_sets s on s.id = a.set_id "
						+ "where s.owner_id <> a.user_id and a.status = 'DONE' order by a.id, aa.id");
		Map<Long, Boolean> weakQuestion = new HashMap<>();
		Set<String> voted = new HashSet<>();
		tx.executeWithoutResult(status -> {
			for (Map<String, Object> row : solved) {
				Long userId = ((Number) row.get("user_id")).longValue();
				Long setId = ((Number) row.get("set_id")).longValue();
				Long questionId = ((Number) row.get("question_id")).longValue();
				boolean correct = (Boolean) row.get("is_correct");
				if (rng.nextDouble() > 0.55 || !voted.add(questionId + ":" + userId)) {
					continue;
				}
				boolean weak = weakQuestion.computeIfAbsent(questionId, id -> !teacherSetIds.contains(setId) && rng.nextDouble() < 0.14);
				double up = weak ? 0.3 : upRate.get(setId);
				boolean like = rng.nextDouble() < up;
				VoteReason reason = like ? null : reasonFor(correct, rng);
				questionRepository.findById(questionId)
						.ifPresent(q -> voteRepository.save(new QuestionVote(q, userId, like ? VoteType.UP : VoteType.DOWN, reason)));
			}
		});
		voteRepository.flush();

		List<Map<String, Object>> questions = jdbc.queryForList(
				"select q.id, q.set_id from questions q join question_sets s on s.id = q.set_id where s.owner_id in ("
						+ ownerIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")) + ") order by q.id");
		tx.executeWithoutResult(status -> {
			for (Map<String, Object> row : questions) {
				Long questionId = ((Number) row.get("id")).longValue();
				Long setId = ((Number) row.get("set_id")).longValue();
				double roll = rng.nextDouble();
				ReviewVerdict verdict = null;
				String issues = "";
				if (teacherSetIds.contains(setId) || roll < 0.62) {
					verdict = ReviewVerdict.PASS;
				} else if (roll < 0.84) {
					verdict = ReviewVerdict.WARN;
					issues = AI_ISSUES.get(rng.nextInt(AI_ISSUES.size()));
				}
				if (verdict != null) {
					final ReviewVerdict v = verdict;
					final String text = issues;
					questionRepository.findById(questionId).ifPresent(q -> reviewRepository.save(new QuestionReview(q, v, text)));
				}
			}
		});
		reviewRepository.flush();

		tx.executeWithoutResult(status -> {
			for (Map<String, Object> row : questions) {
				questionRepository.findById(((Number) row.get("id")).longValue()).ifPresent(quality::recompute);
			}
		});
		for (Long setId : upRate.keySet()) {
			metrics.refresh(setId);
		}
		log.info("시연 데이터: 신뢰도 평가 {}건과 AI 검증 결과를 넣었습니다.", voted.size());
	}

	private static VoteReason reasonFor(boolean correct, Random rng) {
		double roll = rng.nextDouble();
		if (correct) {
			return roll < 0.5 ? VoteReason.TOO_EASY : roll < 0.8 ? VoteReason.AMBIGUOUS : VoteReason.OTHER;
		}
		return roll < 0.35 ? VoteReason.AMBIGUOUS : roll < 0.6 ? VoteReason.TOO_HARD : roll < 0.85 ? VoteReason.WRONG_ANSWER : VoteReason.OTHER;
	}

	private static User pickOther(List<User> users, Long excludeId, Random rng) {
		User u;
		do {
			u = users.get(rng.nextInt(users.size()));
		} while (u.getId().equals(excludeId));
		return u;
	}

	private static String pickText(List<String> texts, Random rng) {
		return texts.get(rng.nextInt(texts.size()));
	}

	private static String label(Difficulty d) {
		return switch (d) {
			case EASY -> "쉬운";
			case MEDIUM -> "보통";
			case HARD -> "어려운";
		};
	}
}
