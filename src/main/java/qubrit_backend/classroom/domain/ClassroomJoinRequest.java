package qubrit_backend.classroom.domain;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "classroom_join_requests", uniqueConstraints = @UniqueConstraint(columnNames = { "classroom_id", "user_id" }))
public class ClassroomJoinRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "classroom_id", nullable = false)
	private Long classroomId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "requested_at", nullable = false)
	private Instant requestedAt = Instant.now();

	protected ClassroomJoinRequest() {
	}

	public ClassroomJoinRequest(Long classroomId, Long userId) {
		this.classroomId = classroomId;
		this.userId = userId;
	}

	public Long getId() { return id; }
	public Long getClassroomId() { return classroomId; }
	public Long getUserId() { return userId; }
	public Instant getRequestedAt() { return requestedAt; }
}
