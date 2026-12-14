package qubrit_backend.quiz.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {

	List<AttemptAnswer> findByAttemptId(Long attemptId);

	Optional<AttemptAnswer> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);

	// [과목 이름, 정답 여부, 개수]
	@Query("select t.questionSet.subject.name, a.correct, count(a) from AttemptAnswer a join a.attempt t where t.userId = :userId group by t.questionSet.subject.name, a.correct")
	List<Object[]> subjectStats(@Param("userId") Long userId);

	@Query("select a.answeredAt from AttemptAnswer a join a.attempt t where t.userId = :userId and a.answeredAt >= :since")
	List<java.time.Instant> answeredSince(@Param("userId") Long userId, @Param("since") java.time.Instant since);

	@Query("select a.attempt.id, count(a) from AttemptAnswer a where a.attempt.id in :attemptIds group by a.attempt.id")
	List<Object[]> countByAttempts(@Param("attemptIds") List<Long> attemptIds);

	/** 이 문제들(복습용 복사본 포함)에 내가 냈던 틀린 답, 최근 순 */
	@Query("""
			select a from AttemptAnswer a
			where a.attempt.userId = :userId and a.correct = false
			  and (a.question.id in :questionIds or a.question.originQuestionId in :questionIds)
			order by a.answeredAt desc""")
	List<AttemptAnswer> myWrongAnswers(@Param("userId") Long userId, @Param("questionIds") List<Long> questionIds);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from AttemptAnswer a where a.question.id = :questionId")
	void deleteByQuestionId(@Param("questionId") Long questionId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from AttemptAnswer a where a.attempt.id in (select t.id from Attempt t where t.questionSet.id = :setId)")
	void deleteBySetId(@Param("setId") Long setId);
}
