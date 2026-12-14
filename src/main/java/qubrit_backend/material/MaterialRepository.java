package qubrit_backend.material;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaterialRepository extends JpaRepository<Material, Long> {

	// 빈 문자열/0/false는 조건 없음. 학급 자료는 그 학급 멤버와 올린 사람에게만 보인다
	@Query("""
			select m from Material m
			where (m.classroomId is null or m.uploaderId = :userId or m.classroomId in (
			          select cm.classroom.id from qubrit_backend.classroom.domain.ClassroomMember cm where cm.userId = :userId))
			  and (:classroomId = 0 or m.classroomId = :classroomId)
			  and (:subject = '' or m.subject.name = :subject)
			  and (:extension = '' or lower(m.fileName) like concat('%.', :extension))
			  and (:favorite = false or exists (select 1 from MaterialFavorite f where f.materialId = m.id and f.userId = :userId))
			  and (lower(m.title) like lower(concat('%', :q, '%'))
			       or m.uploaderId in (select u.id from User u where lower(u.nickname) like lower(concat('%', :q, '%'))))
			order by m.createdAt desc""")
	Page<Material> search(@Param("userId") Long userId, @Param("classroomId") long classroomId,
			@Param("subject") String subject, @Param("extension") String extension,
			@Param("favorite") boolean favorite, @Param("q") String q, Pageable pageable);
}
