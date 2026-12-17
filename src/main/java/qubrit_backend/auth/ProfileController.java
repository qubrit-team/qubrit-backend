package qubrit_backend.auth;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.auth.domain.User;
import qubrit_backend.auth.domain.UserRepository;

@Tag(name = "내 프로필", description = "온보딩에서 받는 학교·학과·관심 과목")
@RestController
@RequestMapping("/api/me/profile")
public class ProfileController {

	private final UserRepository userRepository;

	public ProfileController(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Operation(summary = "내 프로필 조회")
	@GetMapping
	@Transactional(readOnly = true)
	public ProfileDto get(@AuthenticationPrincipal Long userId) {
		return toDto(find(userId));
	}

	@Operation(summary = "프로필 저장(온보딩)")
	@PutMapping
	@Transactional
	public ProfileDto save(@AuthenticationPrincipal Long userId, @Valid @RequestBody ProfileRequest req) {
		User user = find(userId);
		user.onboard(blankToNull(req.school()),
				req.subjects() == null ? List.of() : req.subjects().stream().distinct().toList());
		user.changeAffiliation(blankToNull(req.department()), req.grade(), req.classNo());
		return toDto(user);
	}

	private User find(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static ProfileDto toDto(User u) {
		return new ProfileDto(u.getEmail(), u.getNickname(), u.getSchool(), u.getDepartment(), u.getGrade(),
				u.getClassNo(), List.copyOf(u.getSubjects()));
	}
}
