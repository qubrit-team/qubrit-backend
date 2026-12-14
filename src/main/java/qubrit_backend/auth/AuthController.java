package qubrit_backend.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import qubrit_backend.auth.dto.CodeVerifyRequest;
import qubrit_backend.auth.dto.EmailCheckResponse;
import qubrit_backend.auth.dto.EmailRequest;
import qubrit_backend.auth.dto.LoginRequest;
import qubrit_backend.auth.dto.PasswordResetRequest;
import qubrit_backend.auth.dto.SignupRequest;
import qubrit_backend.auth.dto.TokenResponse;

@Tag(name = "인증", description = "회원가입 / 로그인 / 내 정보 조회")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@Operation(summary = "회원가입", description = "이메일, 비밀번호(영문+숫자+특수문자, 8자 이상), 닉네임(2~10자), 관심 과목으로 가입합니다.")
	@ApiResponse(responseCode = "201", description = "가입 성공")
	@ApiResponse(responseCode = "400", description = "입력값 오류 (이메일 형식, 비밀번호 8자 미만 등)")
	@ApiResponse(responseCode = "409", description = "이미 사용 중인 이메일")
	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public void signup(@Valid @RequestBody SignupRequest req) {
		authService.signup(req);
	}

	@Operation(summary = "이메일 중복확인", description = "available이 true면 가입에 사용할 수 있는 이메일입니다.")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	@GetMapping("/check-email")
	public EmailCheckResponse checkEmail(@RequestParam String email) {
		return authService.checkEmail(email);
	}

	@Operation(summary = "인증코드 발송", description = "이메일로 6자리 인증코드를 보냅니다. 5분간 유효하며 재발송은 60초 후 가능합니다.")
	@ApiResponse(responseCode = "200", description = "발송 성공")
	@ApiResponse(responseCode = "409", description = "이미 사용 중인 이메일")
	@ApiResponse(responseCode = "429", description = "너무 빠른 재요청")
	@PostMapping("/send-code")
	public void sendCode(@Valid @RequestBody EmailRequest req) {
		authService.sendCode(req.email());
	}

	@Operation(summary = "비밀번호 재설정 인증코드 발송", description = "가입된 이메일로 6자리 인증코드를 보냅니다. 확인은 /verify-code를 사용합니다.")
	@ApiResponse(responseCode = "200", description = "발송 성공")
	@ApiResponse(responseCode = "404", description = "가입되지 않은 이메일")
	@ApiResponse(responseCode = "429", description = "너무 빠른 재요청")
	@PostMapping("/password/send-code")
	public void sendResetCode(@Valid @RequestBody EmailRequest req) {
		authService.sendResetCode(req.email());
	}

	@Operation(summary = "비밀번호 재설정", description = "재설정 인증코드와 새 비밀번호를 함께 보냅니다.")
	@ApiResponse(responseCode = "204", description = "변경 성공")
	@ApiResponse(responseCode = "400", description = "코드 불일치/만료 또는 비밀번호 조건 미달")
	@PostMapping("/password/reset")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void resetPassword(@Valid @RequestBody PasswordResetRequest req) {
		authService.resetPassword(req);
	}

	@Operation(summary = "인증코드 확인", description = "일치하면 해당 이메일로 가입할 수 있게 됩니다.")
	@ApiResponse(responseCode = "200", description = "인증 성공")
	@ApiResponse(responseCode = "400", description = "코드 불일치/만료")
	@PostMapping("/verify-code")
	public void verifyCode(@Valid @RequestBody CodeVerifyRequest req) {
		authService.verifyCode(req.email(), req.code());
	}

	@Operation(summary = "로그인", description = "성공하면 accessToken을 반환합니다.")
	@ApiResponse(responseCode = "200", description = "로그인 성공")
	@ApiResponse(responseCode = "401", description = "이메일 또는 비밀번호 불일치")
	@PostMapping("/login")
	public TokenResponse login(@Valid @RequestBody LoginRequest req) {
		return authService.login(req);
	}

	// JWT 필터가 등록한 userId
	@Operation(summary = "내 정보 조회", description = "Authorization 헤더의 토큰으로 현재 로그인한 사용자를 조회합니다.")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	@ApiResponse(responseCode = "401", description = "토큰이 없거나 유효하지 않음")
	@GetMapping("/me")
	public TokenResponse me(@AuthenticationPrincipal Long userId) {
		return authService.me(userId);
	}
}
