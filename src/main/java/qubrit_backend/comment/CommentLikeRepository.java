package qubrit_backend.comment;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

	List<CommentLike> findByCommentIdIn(Collection<Long> commentIds);

	Optional<CommentLike> findByCommentIdAndUserId(Long commentId, Long userId);

	void deleteByCommentId(Long commentId);
}
