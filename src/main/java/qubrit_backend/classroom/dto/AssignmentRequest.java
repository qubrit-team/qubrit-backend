package qubrit_backend.classroom.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignmentRequest(@NotBlank @Size(max = 100) String title, @NotNull LocalDate dueDate, Long setId) {
}
