package qubrit_backend.interview;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

	List<Interview> findByUserIdOrderByCreatedAtDesc(Long userId);
}
