package qubrit_backend.classroom;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Component;
import qubrit_backend.classroom.domain.Classroom;
import qubrit_backend.classroom.domain.ClassroomRepository;

/** 참여 코드는 HB2-3K 모양이고 7일 뒤 만료된다. */
@Component
public class JoinCodes {

	// 헷갈리는 글자(0/O, 1/I)는 뺀 참여 코드 문자
	private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final Duration VALID_FOR = Duration.ofDays(7);
	private static final SecureRandom RANDOM = new SecureRandom();

	private final ClassroomRepository repository;

	public JoinCodes(ClassroomRepository repository) {
		this.repository = repository;
	}

	public String next() {
		while (true) {
			String code = pick(3) + "-" + pick(2);
			if (!repository.existsByJoinCode(code)) {
				return code;
			}
		}
	}

	public Instant expiry() {
		return Instant.now().plus(VALID_FOR);
	}

	/** 공백과 대소문자를 무시하고, 가운데 하이픈을 빼고 입력해도 찾는다. */
	public Classroom find(String input) {
		String code = input.replaceAll("\\s", "").toUpperCase();
		if (code.length() == 5 && !code.contains("-")) {
			code = code.substring(0, 3) + "-" + code.substring(3);
		}
		Classroom room = repository.findByJoinCode(code)
				.orElseThrow(() -> ClassroomErrors.notFound("참여 코드를 찾을 수 없습니다."));
		if (room.isCodeExpired()) {
			throw ClassroomErrors.gone("만료된 참여 코드입니다. 방장에게 새 코드를 받아 주세요.");
		}
		return room;
	}

	private static String pick(int length) {
		StringBuilder sb = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
		}
		return sb.toString();
	}
}
