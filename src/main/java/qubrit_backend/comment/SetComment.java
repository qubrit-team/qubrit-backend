package qubrit_backend.comment;

import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "set_comments")
public class SetComment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "set_id", nullable = false)
	private Long setId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	// 답글이면 원댓글 id
	@Column(name = "parent_id")
	private Long parentId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private CommentType type;

	@Column(nullable = false, length = 500)
	private String content;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	protected SetComment() {
	}

	public SetComment(Long setId, Long userId, Long parentId, CommentType type, String content) {
		this.setId = setId;
		this.userId = userId;
		this.parentId = parentId;
		this.type = type;
		this.content = content;
	}

	public Long getId() { return id; }
	public Long getSetId() { return setId; }
	public Long getUserId() { return userId; }
	public Long getParentId() { return parentId; }
	public CommentType getType() { return type; }
	public String getContent() { return content; }
	public Instant getCreatedAt() { return createdAt; }
}
