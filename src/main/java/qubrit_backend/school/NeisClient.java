package qubrit_backend.school;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class NeisClient {

	private static final Logger log = LoggerFactory.getLogger(NeisClient.class);
	private static final int TIMEOUT_MS = 4000;

	private final Map<String, List<String>> cache = new ConcurrentHashMap<>();
	private final JsonMapper mapper = JsonMapper.builder().build();
	private final RestClient restClient;
	private final String baseUrl;
	private final String key;

	public NeisClient(@Value("${neis.base-url:https://open.neis.go.kr/hub}") String baseUrl,
			@Value("${neis.key:}") String key) {
		var factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(TIMEOUT_MS);
		factory.setReadTimeout(TIMEOUT_MS);
		this.restClient = RestClient.builder().requestFactory(factory).build();
		this.baseUrl = baseUrl;
		this.key = key.strip();
	}

	public List<String> departments(String schoolName) {
		List<String> cached = cache.get(schoolName);
		if (cached != null) {
			return cached;
		}
		try {
			List<String> found = load(schoolName);
			if (!found.isEmpty()) {
				cache.put(schoolName, found);
			}
			return found;
		}
		catch (RuntimeException e) {
			log.warn("NEIS 학과 조회 실패: {}", e.getClass().getSimpleName());
			return List.of();
		}
	}

	private List<String> load(String schoolName) {
		JsonNode school = rows("schoolInfo", Map.of("SCHUL_NM", schoolName)).stream()
				.filter(r -> r.path("SCHUL_NM").asString("").equals(schoolName))
				.findFirst().orElse(null);
		if (school == null) {
			return List.of();
		}
		LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
		int year = today.getMonthValue() < 3 ? today.getYear() - 1 : today.getYear();
		var names = new TreeSet<String>();
		// 인증키가 없으면 한 번에 5건만 오므로 학년별로 나눠 요청한다
		for (int grade = 1; grade <= 3; grade++) {
			rows("classInfo", Map.of(
					"ATPT_OFCDC_SC_CODE", school.path("ATPT_OFCDC_SC_CODE").asString(""),
					"SD_SCHUL_CODE", school.path("SD_SCHUL_CODE").asString(""),
					"AY", String.valueOf(year),
					"GRADE", String.valueOf(grade)))
					.stream()
					.map(r -> r.path("DDDEP_NM").asString("").strip())
					.filter(n -> !n.isEmpty() && n.length() <= 40 && !n.contains("일반") && !n.contains("공통"))
					.forEach(names::add);
		}
		return List.copyOf(names);
	}

	private List<JsonNode> rows(String service, Map<String, String> params) {
		var builder = UriComponentsBuilder.fromUriString(baseUrl + "/" + service).queryParam("Type", "json");
		if (!key.isEmpty()) {
			builder.queryParam("KEY", key).queryParam("pSize", 1000);
		}
		params.forEach(builder::queryParam);
		URI uri = builder.build().encode().toUri();
		String body = restClient.get().uri(uri).retrieve().body(String.class);
		var rows = new ArrayList<JsonNode>();
		if (body != null) {
			mapper.readTree(body).path(service).path(1).path("row").forEach(rows::add);
		}
		return rows;
	}
}
