package qubrit_backend.material;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import qubrit_backend.auth.domain.User;
import qubrit_backend.classroom.domain.ClassroomMemberRepository;
import qubrit_backend.quiz.QuestionSetService;
import qubrit_backend.quiz.domain.QuestionSet;
import qubrit_backend.quiz.domain.QuestionSetRepository;
import qubrit_backend.quiz.domain.SetStatus;
import qubrit_backend.quiz.domain.Visibility;
import qubrit_backend.quiz.dto.SetSummary;
import qubrit_backend.auth.domain.UserRepository;
import qubrit_backend.quiz.dto.PageResponse;
import qubrit_backend.subject.SubjectRepository;

@Service
public class MaterialService {

	// 확장자 → 허용하는 MIME. 클라이언트가 보낸 Content-Type은 믿지 않고 확장자로 정한다.
	private static final Map<String, String> TYPES = Map.of(
			"pdf", "application/pdf",
			"doc", "application/msword",
			"docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
			"txt", "text/plain",
			"md", "text/plain",
			"png", "image/png",
			"jpg", "image/jpeg",
			"jpeg", "image/jpeg");

	private final MaterialRepository materialRepository;
	private final SubjectRepository subjectRepository;
	private final UserRepository userRepository;
	private final FileStorage storage;
	private final MaterialFavoriteRepository favoriteRepository;
	private final ClassroomMemberRepository memberRepository;
	private final QuestionSetRepository setRepository;
	private final QuestionSetService setService;

	public MaterialService(MaterialRepository materialRepository, SubjectRepository subjectRepository,
			UserRepository userRepository, FileStorage storage, MaterialFavoriteRepository favoriteRepository,
			ClassroomMemberRepository memberRepository, QuestionSetRepository setRepository,
			QuestionSetService setService) {
		this.favoriteRepository = favoriteRepository;
		this.memberRepository = memberRepository;
		this.setRepository = setRepository;
		this.setService = setService;
		this.materialRepository = materialRepository;
		this.subjectRepository = subjectRepository;
		this.userRepository = userRepository;
		this.storage = storage;
	}

	@Transactional
	public MaterialDto upload(Long userId, MultipartFile file, String title, String subject, String description,
			Long classroomId) {
		if (file.isEmpty()) {
			throw bad("파일을 선택해 주세요.");
		}
		String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
		String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
		String mime = TYPES.get(ext);
		if (mime == null) {
			throw bad("지원하지 않는 파일 형식입니다. (pdf, doc, docx, txt, md, png, jpg)");
		}
		var subjectEntity = subjectRepository.findByName(subject.trim()).orElseThrow(() -> bad("존재하지 않는 과목입니다."));
		String name = (title == null || title.isBlank()) ? original : title.trim();
		if (name.length() > 100) {
			throw bad("제목은 100자 이하여야 합니다.");
		}

		if (description != null && description.length() > 500) {
			throw bad("설명은 500자 이하여야 합니다.");
		}
		if (classroomId != null && !memberRepository.existsByClassroomIdAndUserId(classroomId, userId)) {
			throw bad("참여 중인 학급에만 올릴 수 있습니다.");
		}

		byte[] data;
		try {
			data = file.getBytes();
		} catch (IOException e) {
			throw bad("파일을 읽지 못했습니다.");
		}
		String text = mime.equals("text/plain") ? new String(data, StandardCharsets.UTF_8)
				: ext.equals("docx") ? DocxText.extract(data) : null;
		String path = storage.save(data, "." + ext);
		Material material = new Material(userId, subjectEntity, name, original, mime, data.length, path, text);
		material.describe(description == null || description.isBlank() ? null : description.strip(), classroomId);
		return toDto(materialRepository.save(material), userId, nicknameOf(userId), false);
	}

	@Transactional(readOnly = true)
	public PageResponse<MaterialDto> list(Long userId, Long classroomId, String subject, String type,
			boolean favorite, String q, int page, int size) {
		Page<Material> result = materialRepository.search(userId, classroomId == null ? 0 : classroomId,
				subject == null ? "" : subject.trim(), type == null ? "" : type.trim().toLowerCase(), favorite,
				q == null ? "" : q.trim(), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
		Map<Long, String> nicknames = userRepository
				.findAllById(result.getContent().stream().map(Material::getUploaderId).distinct().toList()).stream()
				.collect(Collectors.toMap(User::getId, User::getNickname));
		Set<Long> favorites = favoriteRepository.findByUserId(userId).stream().map(MaterialFavorite::getMaterialId)
				.collect(Collectors.toSet());
		return PageResponse.of(result,
				m -> toDto(m, userId, nicknames.get(m.getUploaderId()), favorites.contains(m.getId())));
	}

	@Transactional(readOnly = true)
	public MaterialDto get(Long userId, Long id) {
		Material m = requireViewable(userId, id);
		return toDto(m, userId, nicknameOf(m.getUploaderId()),
				favoriteRepository.findByUserIdAndMaterialId(userId, id).isPresent());
	}

	@Transactional
	public void favorite(Long userId, Long id, boolean on) {
		requireViewable(userId, id);
		var current = favoriteRepository.findByUserIdAndMaterialId(userId, id);
		if (on && current.isEmpty()) {
			favoriteRepository.save(new MaterialFavorite(userId, id));
		} else if (!on) {
			current.ifPresent(favoriteRepository::delete);
		}
	}

	/** 이 자료로 만든 문제 세트 */
	@Transactional(readOnly = true)
	public List<SetSummary> linkedSets(Long userId, Long id) {
		requireViewable(userId, id);
		return setService.summaries(visibleSets(userId, id), userId);
	}

	private List<QuestionSet> visibleSets(Long userId, Long materialId) {
		return setRepository.findByMaterialIdOrderByCreatedAtDesc(materialId).stream()
				.filter(s -> s.isOwner(userId)
						|| (s.getStatus() == SetStatus.PUBLISHED && s.getVisibility() != Visibility.PRIVATE))
				.toList();
	}

	public Material requireViewable(Long userId, Long id) {
		Material m = find(id);
		if (m.getClassroomId() != null && !m.getUploaderId().equals(userId)
				&& !memberRepository.existsByClassroomIdAndUserId(m.getClassroomId(), userId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "자료를 찾을 수 없습니다.");
		}
		return m;
	}

	@Transactional
	public void delete(Long userId, Long id) {
		Material m = find(id);
		if (!m.getUploaderId().equals(userId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "올린 사람만 삭제할 수 있습니다.");
		}
		favoriteRepository.deleteByMaterialId(id);
		materialRepository.delete(m);
		storage.delete(m.getStoragePath());
	}

	public Material find(Long id) {
		return materialRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "자료를 찾을 수 없습니다."));
	}

	public byte[] read(Material m) {
		return storage.read(m.getStoragePath());
	}

	private String nicknameOf(Long userId) {
		return userRepository.findById(userId).map(User::getNickname).orElse("");
	}

	private MaterialDto toDto(Material m, Long userId, String nickname, boolean favorite) {
		return new MaterialDto(m.getId(), m.getTitle(), m.getSubject().getName(), m.getFileName(),
				m.getContentType(), m.getSize(), nickname, m.getUploaderId().equals(userId), m.getCreatedAt(),
				m.getDescription(), m.getClassroomId(), favorite, visibleSets(userId, m.getId()).size());
	}

	private static ResponseStatusException bad(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}
