package qubrit_backend.comment;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SetCommentRepository extends JpaRepository<SetComment, Long> {

	List<SetComment> findBySetIdOrderByCreatedAtAsc(Long setId);

	List<SetComment> findByParentId(Long parentId);

	long countBySetId(Long setId);

	@Modifying
	@Query("delete from CommentLike l where l.commentId in (select c.id from SetComment c where c.setId = :setId)")
	void deleteLikesBySetId(@Param("setId") Long setId);

	@Modifying
	@Query("delete from SetComment c where c.setId = :setId")
	void deleteBySetId(@Param("setId") Long setId);
}
