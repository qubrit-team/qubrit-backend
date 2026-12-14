package qubrit_backend.report;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "reports", uniqueConstraints = @UniqueConstraint(columnNames = { "reporter_id", "target_type", "target_id" }))
public class Report {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "reporter_id", nullable = false)
	private Long reporterId;

	@Enumerated(EnumType.STRING)
	@Column(name = "target_type", nullable = false)
	private ReportTarget targetType;

	@Column(name = "target_id", nullable = false)
	private Long targetId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ReportReason reason;

	@Column(length = 500)
	private String description;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	protected Report() {
	}

	public Report(Long reporterId, ReportTarget targetType, Long targetId) {
		this.reporterId = reporterId;
		this.targetType = targetType;
		this.targetId = targetId;
	}

	public void fill(ReportReason reason, String description) {
		this.reason = reason;
		this.description = description;
		this.createdAt = Instant.now();
	}
}
