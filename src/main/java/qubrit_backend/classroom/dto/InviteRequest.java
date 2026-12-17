package qubrit_backend.classroom.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record InviteRequest(@NotBlank @Email String email) {
}
