package qubrit_backend.material;

import jakarta.persistence.*;

@Entity
@Table(name = "material_favorites", uniqueConstraints = @UniqueConstraint(columnNames = { "user_id", "material_id" }))
public class MaterialFavorite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "material_id", nullable = false)
	private Long materialId;

	protected MaterialFavorite() {
	}

	public MaterialFavorite(Long userId, Long materialId) {
		this.userId = userId;
		this.materialId = materialId;
	}

	public Long getMaterialId() { return materialId; }
}
