package qubrit_backend.classroom;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import qubrit_backend.classroom.dto.*;

@Tag(name = "학급 방", description = "피드, 학교 기출, 친구 문제, 멤버, 초대")
@RestController
@RequestMapping("/api/classrooms")
public class ClassroomRoomController {

	private final ClassroomRoomService service;

	public ClassroomRoomController(ClassroomRoomService service) {
		this.service = service;
	}

	@Operation(summary = "학급 방 정보", description = "멤버만 볼 수 있습니다.")
	@GetMapping("/{classroomId}")
	public RoomDetail detail(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId) {
		return service.detail(userId, classroomId);
	}

	@Operation(summary = "새 소식")
	@GetMapping("/{classroomId}/feed")
	public List<FeedItem> feed(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId) {
		return service.feed(userId, classroomId);
	}

	@Operation(summary = "학급에 올라온 문제", description = "kind=EXAM(학교 기출) 또는 FRIEND(친구 문제)")
	@GetMapping("/{classroomId}/sets")
	public List<RoomSet> sets(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId,
			@RequestParam(required = false) String kind) {
		return service.sets(userId, classroomId, kind);
	}

	@Operation(summary = "학급에 문제 올리기")
	@PostMapping("/{classroomId}/sets")
	@ResponseStatus(HttpStatus.CREATED)
	public void share(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId,
			@Valid @RequestBody ShareRequest req) {
		service.share(userId, classroomId, req);
	}

	@Operation(summary = "멤버 목록")
	@GetMapping("/{classroomId}/members")
	public List<RoomMember> members(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId) {
		return service.members(userId, classroomId);
	}

	@Operation(summary = "공지 쓰기", description = "방장만 가능합니다.")
	@PostMapping("/{classroomId}/notices")
	@ResponseStatus(HttpStatus.CREATED)
	public void notice(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId,
			@Valid @RequestBody NoticeRequest req) {
		service.writeNotice(userId, classroomId, req.content());
	}

	@Operation(summary = "과제 내기", description = "방장만 가능합니다. 마감은 그 날 23:59입니다.")
	@PostMapping("/{classroomId}/assignments")
	@ResponseStatus(HttpStatus.CREATED)
	public void assignment(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId,
			@Valid @RequestBody AssignmentRequest req) {
		service.createAssignment(userId, classroomId, req);
	}

	@Operation(summary = "참여 코드 새로 만들기", description = "방장만 가능합니다.")
	@PostMapping("/{classroomId}/code")
	public RoomDetail renewCode(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId) {
		return service.renewCode(userId, classroomId);
	}

	@Operation(summary = "이메일로 초대")
	@PostMapping("/{classroomId}/invites")
	@ResponseStatus(HttpStatus.CREATED)
	public void invite(@AuthenticationPrincipal Long userId, @PathVariable Long classroomId,
			@Valid @RequestBody InviteRequest req) {
		service.invite(userId, classroomId, req.email());
	}

	@Operation(summary = "초대 코드 미리 보기")
	@GetMapping("/preview")
	public InvitePreview preview(@AuthenticationPrincipal Long userId, @RequestParam String code) {
		return service.preview(userId, code);
	}
}
