package qubrit_backend.classroom.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClassroomMemberRepository extends JpaRepository<ClassroomMember, Long> {

	boolean existsByClassroomIdAndUserId(Long classroomId, Long userId);

	@Query("select count(m) > 0 from ClassroomMember m where m.userId = :ownerId and m.classroom.id in "
			+ "(select m2.classroom.id from ClassroomMember m2 where m2.userId = :userId)")
	boolean isClassmate(@Param("userId") Long userId, @Param("ownerId") Long ownerId);

	@Query("select m.userId from ClassroomMember m where m.classroom.id = :classroomId order by m.joinedAt, m.id")
	List<Long> memberIds(@Param("classroomId") Long classroomId);

	/** 학급별 멤버 수: [학급 id, 멤버 수] */
	@Query("select m.classroom.id, count(m) from ClassroomMember m where m.classroom.id in :ids group by m.classroom.id")
	List<Object[]> countByClassrooms(@Param("ids") List<Long> ids);
}
