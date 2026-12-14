package qubrit_backend.classroom.domain;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "classroom_notices")
public class ClassroomNotice {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "classroom_id", nullable = false)
	private Long classroomId;

	@Column(nullable = false, length = 500)
	private String content;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	protected ClassroomNotice() {
	}

	public ClassroomNotice(Long classroomId, String content) {
		this.classroomId = classroomId;
		this.content = content;
	}

	public Long getId() { return id; }
	public Long getClassroomId() { return classroomId; }
	public String getContent() { return content; }
	public Instant getCreatedAt() { return createdAt; }
}
