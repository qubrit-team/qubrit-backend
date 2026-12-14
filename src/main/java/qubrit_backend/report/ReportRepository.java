package qubrit_backend.report;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

	Optional<Report> findByReporterIdAndTargetTypeAndTargetId(Long reporterId, ReportTarget targetType, Long targetId);
}
