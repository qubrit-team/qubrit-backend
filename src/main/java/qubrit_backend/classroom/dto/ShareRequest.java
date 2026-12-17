package qubrit_backend.classroom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShareRequest(@NotNull Long setId, @Pattern(regexp = "EXAM|FRIEND") String kind,
		@Size(max = 40) String examTerm) {
}
