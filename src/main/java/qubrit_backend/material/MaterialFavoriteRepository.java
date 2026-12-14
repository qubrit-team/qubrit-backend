package qubrit_backend.material;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialFavoriteRepository extends JpaRepository<MaterialFavorite, Long> {

	Optional<MaterialFavorite> findByUserIdAndMaterialId(Long userId, Long materialId);

	List<MaterialFavorite> findByUserId(Long userId);

	void deleteByMaterialId(Long materialId);
}
