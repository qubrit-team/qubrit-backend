package qubrit_backend.auth;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(@Size(max = 50) String school, @Size(max = 40) String department,
		@Min(1) @Max(6) Integer grade, @Min(1) @Max(30) Integer classNo,
		@Size(max = 15) List<@NotBlank @Size(max = 30) String> subjects) {
}
