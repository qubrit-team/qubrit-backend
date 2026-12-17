package qubrit_backend.classroom.domain;

import java.time.Instant;

import jakarta.persistence.*;

/** 학급에 공유된 기출(문제 세트) */
@Entity
@Table(name = "classroom_sets", uniqueConstraints = @UniqueConstraint(columnNames = { "classroom_id", "set_id" }))
public class ClassroomSet {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "classroom_id", nullable = false)
	private Long classroomId;

	@Column(name = "set_id", nullable = false)
	private Long setId;

	@Column(name = "shared_at", nullable = false)
	private Instant sharedAt;

	// EXAM(학교 기출) | FRIEND(친구 문제). 예전 데이터는 null이며 학교 기출로 본다
	@Column(length = 10)
	private String kind;

	// 예: 2025 2학기 기말고사
	@Column(name = "exam_term", length = 40)
	private String examTerm;

	@Column(name = "uploader_id")
	private Long uploaderId;

	protected ClassroomSet() {
	}

	public ClassroomSet(Long classroomId, Long setId, Instant sharedAt) {
		this.classroomId = classroomId;
		this.setId = setId;
		this.sharedAt = sharedAt;
	}

	public void describe(String kind, String examTerm, Long uploaderId) {
		this.kind = kind;
		this.examTerm = examTerm;
		this.uploaderId = uploaderId;
	}

	public String getKind() { return kind == null ? "EXAM" : kind; }
	public String getExamTerm() { return examTerm; }
	public Long getUploaderId() { return uploaderId; }
	public Long getClassroomId() { return classroomId; }
	public Long getSetId() { return setId; }
	public Instant getSharedAt() { return sharedAt; }
}
