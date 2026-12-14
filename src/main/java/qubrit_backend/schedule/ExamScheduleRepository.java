package qubrit_backend.schedule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamScheduleRepository extends JpaRepository<ExamSchedule, Long> {

	List<ExamSchedule> findByUserIdAndDateGreaterThanEqualOrderByDateAscIdAsc(Long userId, LocalDate from);
}
