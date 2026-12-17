package qubrit_backend.quiz.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import qubrit_backend.ai.Difficulty;

public interface QuestionSetRepository extends JpaRepository<QuestionSet, Long> {

	List<QuestionSet> findByMaterialIdOrderByCreatedAtDesc(Long materialId);

	Optional<QuestionSet> findByShareCode(String shareCode);

	boolean existsByShareCode(String shareCode);

	// subject/q는 빈 문자열이면 조건 없음 (PostgreSQL에서 null 파라미터 타입 추론 오류를 피하기 위함)
	@Query("""
			select s from QuestionSet s
			where s.ownerId = :userId
			  and s.reviewSet = false
			  and (:subject = '' or s.subject.name = :subject)
			  and lower(s.title) like lower(concat('%', :q, '%'))
			order by s.createdAt desc""")
	Page<QuestionSet> findMine(@Param("userId") Long userId, @Param("subject") String subject,
			@Param("q") String q, Pageable pageable);

	@Query("""
			select s from QuestionSet s
			where s.status = qubrit_backend.quiz.domain.SetStatus.PUBLISHED
			  and (s.visibility = qubrit_backend.quiz.domain.Visibility.PUBLIC
			       or (s.classroomOnly = true and s.ownerId in (
			           select m2.userId from qubrit_backend.classroom.domain.ClassroomMember m2
			           where m2.classroom.id in (
			               select m.classroom.id from qubrit_backend.classroom.domain.ClassroomMember m where m.userId = :userId))))
			  and (:subject = '' or s.subject.name = :subject)
			  and lower(s.title) like lower(concat('%', :q, '%'))
			order by s.createdAt desc""")
	Page<QuestionSet> findPublic(@Param("userId") Long userId, @Param("subject") String subject, @Param("q") String q, Pageable pageable);

	// 검색 조건: 빈 문자열/0/false는 조건 없음
	String SEARCH = """
			select s from QuestionSet s left join SetMetrics m on m.setId = s.id
			where s.status = qubrit_backend.quiz.domain.SetStatus.PUBLISHED
			  and s.reviewSet = false
			  and (s.visibility = qubrit_backend.quiz.domain.Visibility.PUBLIC
			       or (s.classroomOnly = true and s.ownerId in (
			           select m2.userId from qubrit_backend.classroom.domain.ClassroomMember m2
			           where m2.classroom.id in (
			               select m1.classroom.id from qubrit_backend.classroom.domain.ClassroomMember m1 where m1.userId = :userId))))
			  and (:subject = '' or s.subject.name = :subject)
			  and (lower(s.title) like lower(concat('%', :q, '%'))
			       or exists (select 1 from QuestionSet s2 join s2.tags t2 where s2 = s and lower(t2) like lower(concat('%', :q, '%'))))
			  and (:department = '' or s.department = :department)
			  and (:grade = 0 or s.grade = :grade)
			  and (:anyDifficulty = true or m.difficulty in :difficulties)
			  and (:minTrust = 0 or m.trustScore >= :minTrust)
			  and (:anyType = true or exists (select 1 from Question qu where qu.questionSet = s and qu.type in :types))
			  and (:anyTag = true or exists (select 1 from QuestionSet s3 join s3.tags t3 where s3 = s and t3 in :tags))
			  and (:excludeSolved = false or not exists (select 1 from Attempt a where a.questionSet = s
			       and a.userId = :userId and a.status = qubrit_backend.quiz.domain.AttemptStatus.DONE))
			""";

	@Query(SEARCH + " order by s.createdAt desc")
	Page<QuestionSet> searchLatest(@Param("userId") Long userId, @Param("subject") String subject, @Param("q") String q,
			@Param("department") String department, @Param("grade") int grade,
			@Param("anyDifficulty") boolean anyDifficulty, @Param("difficulties") List<Difficulty> difficulties,
			@Param("minTrust") int minTrust, @Param("anyType") boolean anyType, @Param("types") List<QuestionType> types,
			@Param("anyTag") boolean anyTag, @Param("tags") List<String> tags,
			@Param("excludeSolved") boolean excludeSolved, Pageable pageable);

	// 인기순: 풀이 시작 횟수가 많은 세트부터 (같으면 최신순)
	@Query(SEARCH + " order by (select count(c) from Attempt c where c.questionSet = s) desc, s.createdAt desc")
	Page<QuestionSet> searchPopular(@Param("userId") Long userId, @Param("subject") String subject, @Param("q") String q,
			@Param("department") String department, @Param("grade") int grade,
			@Param("anyDifficulty") boolean anyDifficulty, @Param("difficulties") List<Difficulty> difficulties,
			@Param("minTrust") int minTrust, @Param("anyType") boolean anyType, @Param("types") List<QuestionType> types,
			@Param("anyTag") boolean anyTag, @Param("tags") List<String> tags,
			@Param("excludeSolved") boolean excludeSolved, Pageable pageable);

	// 신뢰도순: 문제 평가(👍 +1, 👎 -1) 합계가 높은 세트부터 (같으면 최신순)
	@Query(SEARCH + """
			 order by (select coalesce(sum(case when v.vote = qubrit_backend.review.VoteType.UP then 1 else -1 end), 0)
			           from QuestionVote v where v.question.questionSet = s) desc, s.createdAt desc""")
	Page<QuestionSet> searchTrusted(@Param("userId") Long userId, @Param("subject") String subject, @Param("q") String q,
			@Param("department") String department, @Param("grade") int grade,
			@Param("anyDifficulty") boolean anyDifficulty, @Param("difficulties") List<Difficulty> difficulties,
			@Param("minTrust") int minTrust, @Param("anyType") boolean anyType, @Param("types") List<QuestionType> types,
			@Param("anyTag") boolean anyTag, @Param("tags") List<String> tags,
			@Param("excludeSolved") boolean excludeSolved, Pageable pageable);

	List<QuestionSet> findByOwnerIdInAndReviewSetFalseAndStatus(List<Long> ownerIds, SetStatus status);

	long countByOwnerIdAndReviewSetFalseAndStatus(Long ownerId, SetStatus status);

	@Query("""
			select t from QuestionSet s join s.tags t
			where s.status = qubrit_backend.quiz.domain.SetStatus.PUBLISHED
			  and s.visibility = qubrit_backend.quiz.domain.Visibility.PUBLIC
			group by t order by count(t) desc, t""")
	List<String> popularTags(Pageable pageable);
}
