package qubrit_backend.schedule;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ScheduleRequest(@NotBlank @Size(max = 50) String title, @NotNull LocalDate date,
		@Size(max = 20) String period) {
}
