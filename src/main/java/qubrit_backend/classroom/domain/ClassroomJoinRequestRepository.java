package qubrit_backend.classroom.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomJoinRequestRepository extends JpaRepository<ClassroomJoinRequest, Long> {

	boolean existsByClassroomIdAndUserId(Long classroomId, Long userId);

	List<ClassroomJoinRequest> findByClassroomIdOrderByRequestedAtAsc(Long classroomId);

	void deleteByClassroomIdAndUserId(Long classroomId, Long userId);
}
