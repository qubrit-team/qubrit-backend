package qubrit_backend.comment;

import jakarta.persistence.*;

@Entity
@Table(name = "comment_likes", uniqueConstraints = @UniqueConstraint(columnNames = { "comment_id", "user_id" }))
public class CommentLike {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "comment_id", nullable = false)
	private Long commentId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	protected CommentLike() {
	}

	public CommentLike(Long commentId, Long userId) {
		this.commentId = commentId;
		this.userId = userId;
	}

	public Long getCommentId() { return commentId; }
	public Long getUserId() { return userId; }
}
