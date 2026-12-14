package qubrit_backend.comment;

import java.time.Instant;
import java.util.List;

public record CommentDto(Long id, String nickname, CommentType type, String content, Instant createdAt,
		long likeCount, boolean liked, boolean mine, boolean setOwner, List<CommentDto> replies) {
}
