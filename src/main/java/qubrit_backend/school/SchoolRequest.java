package qubrit_backend.school;

import java.time.Instant;

import jakarta.persistence.*;

/** 목록에 없는 학교를 등록해 달라는 요청 */
@Entity
@Table(name = "school_requests")
public class SchoolRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 50)
	private String name;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	protected SchoolRequest() {
	}

	public SchoolRequest(Long userId, String name) {
		this.userId = userId;
		this.name = name;
	}
}
