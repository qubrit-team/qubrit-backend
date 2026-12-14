package qubrit_backend.classroom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoticeRequest(@NotBlank @Size(max = 500) String content) {
}
