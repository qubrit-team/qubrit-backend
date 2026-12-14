package qubrit_backend.classroom.domain;

import java.time.Instant;

import jakarta.persistence.*;

/** 학급 과제 (마감일이 있는 숙제) */
@Entity
@Table(name = "classroom_assignments")
public class ClassroomAssignment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "classroom_id", nullable = false)
	private Long classroomId;

	@Column(nullable = false, length = 100)
	private String title;

	@Column(name = "due_at", nullable = false)
	private Instant dueAt;

	// 과제로 풀 문제 세트 (없으면 제목만 있는 과제)
	@Column(name = "set_id")
	private Long setId;

	protected ClassroomAssignment() {
	}

	public ClassroomAssignment(Long classroomId, String title, Instant dueAt) {
		this.classroomId = classroomId;
		this.title = title;
		this.dueAt = dueAt;
	}

	public void assign(Long setId) { this.setId = setId; }

	public Long getId() { return id; }
	public Long getSetId() { return setId; }
	public Long getClassroomId() { return classroomId; }
	public String getTitle() { return title; }
	public Instant getDueAt() { return dueAt; }
}
