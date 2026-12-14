package qubrit_backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 코드 없이 이메일만으로 바꿀 수 없도록 인증코드를 다시 받는다
public record PasswordResetRequest(
		@NotBlank @Email String email,
		@NotBlank String code,
		@NotBlank @Size(min = 8, max = 64)
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$") String password) {
}
