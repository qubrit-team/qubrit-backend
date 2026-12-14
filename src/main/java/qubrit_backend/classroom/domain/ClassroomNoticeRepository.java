package qubrit_backend.classroom.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomNoticeRepository extends JpaRepository<ClassroomNotice, Long> {

	Optional<ClassroomNotice> findFirstByClassroomIdOrderByCreatedAtDesc(Long classroomId);

	List<ClassroomNotice> findByClassroomIdInOrderByCreatedAtDesc(List<Long> classroomIds);
}
