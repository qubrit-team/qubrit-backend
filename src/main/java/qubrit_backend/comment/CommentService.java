package qubrit_backend.comment;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.auth.domain.User;
import qubrit_backend.auth.domain.UserRepository;
import qubrit_backend.quiz.QuestionSetService;
import qubrit_backend.quiz.domain.QuestionSet;

@Service
public class CommentService {

	private final SetCommentRepository commentRepository;
	private final CommentLikeRepository likeRepository;
	private final QuestionSetService setService;
	private final UserRepository userRepository;

	public CommentService(SetCommentRepository commentRepository, CommentLikeRepository likeRepository,
			QuestionSetService setService, UserRepository userRepository) {
		this.commentRepository = commentRepository;
		this.likeRepository = likeRepository;
		this.setService = setService;
		this.userRepository = userRepository;
	}

	/** sort=likes면 추천순, 아니면 최신순. 답글은 항상 오래된 순. */
	@Transactional(readOnly = true)
	public List<CommentDto> list(Long userId, Long setId, String sort, CommentType type) {
		QuestionSet set = setService.requireViewable(userId, setId);
		List<SetComment> all = commentRepository.findBySetIdOrderByCreatedAtAsc(setId);
		Map<Long, String> nicknames = userRepository
				.findAllById(all.stream().map(SetComment::getUserId).distinct().toList()).stream()
				.collect(Collectors.toMap(User::getId, User::getNickname));
		Map<Long, List<CommentLike>> likes = likeRepository
				.findByCommentIdIn(all.stream().map(SetComment::getId).toList()).stream()
				.collect(Collectors.groupingBy(CommentLike::getCommentId));
		Map<Long, List<SetComment>> replies = all.stream().filter(c -> c.getParentId() != null)
				.collect(Collectors.groupingBy(SetComment::getParentId));

		Function<SetComment, CommentDto> toDto = c -> toDto(c, userId, set, nicknames, likes, List.of());
		Comparator<CommentDto> order = Comparator.comparing(CommentDto::createdAt).reversed();
		if ("likes".equals(sort)) {
			order = Comparator.comparingLong(CommentDto::likeCount).reversed().thenComparing(order);
		}
		return all.stream()
				.filter(c -> c.getParentId() == null && (type == null || c.getType() == type))
				.map(c -> toDto(c, userId, set, nicknames, likes,
						replies.getOrDefault(c.getId(), List.of()).stream().map(toDto).toList()))
				.sorted(order)
				.toList();
	}

	@Transactional
	public CommentDto create(Long userId, Long setId, CommentRequest req) {
		QuestionSet set = setService.requireViewable(userId, setId);
		Long parentId = req.parentId();
		if (parentId != null) {
			SetComment parent = find(parentId);
			if (!parent.getSetId().equals(setId)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "잘못된 답글입니다.");
			}
			// 답글의 답글은 원댓글 아래에 붙인다
			parentId = parent.getParentId() != null ? parent.getParentId() : parent.getId();
		}
		SetComment saved = commentRepository.save(new SetComment(setId, userId, parentId,
				req.type() == null || parentId != null ? CommentType.GENERAL : req.type(), req.content().strip()));
		String nickname = userRepository.findById(userId).map(User::getNickname).orElse(null);
		return toDto(saved, userId, set, Map.of(userId, nickname), Map.of(), List.of());
	}

	@Transactional
	public void delete(Long userId, Long commentId) {
		SetComment comment = find(commentId);
		if (!comment.getUserId().equals(userId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "내가 쓴 코멘트만 지울 수 있습니다.");
		}
		for (SetComment reply : commentRepository.findByParentId(commentId)) {
			likeRepository.deleteByCommentId(reply.getId());
			commentRepository.delete(reply);
		}
		likeRepository.deleteByCommentId(commentId);
		commentRepository.delete(comment);
	}

	/** 누를 때마다 좋아요를 켜고 끈다. 켜졌으면 true. */
	@Transactional
	public boolean toggleLike(Long userId, Long commentId) {
		SetComment comment = find(commentId);
		setService.requireViewable(userId, comment.getSetId());
		var like = likeRepository.findByCommentIdAndUserId(commentId, userId);
		if (like.isPresent()) {
			likeRepository.delete(like.get());
			return false;
		}
		likeRepository.save(new CommentLike(commentId, userId));
		return true;
	}

	private SetComment find(Long id) {
		return commentRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "코멘트를 찾을 수 없습니다."));
	}

	private CommentDto toDto(SetComment c, Long userId, QuestionSet set, Map<Long, String> nicknames,
			Map<Long, List<CommentLike>> likes, List<CommentDto> replies) {
		List<CommentLike> mine = likes.getOrDefault(c.getId(), List.of());
		return new CommentDto(c.getId(), nicknames.get(c.getUserId()), c.getType(), c.getContent(), c.getCreatedAt(),
				mine.size(), mine.stream().anyMatch(l -> l.getUserId().equals(userId)), c.getUserId().equals(userId),
				set.isOwner(c.getUserId()), replies);
	}
}
