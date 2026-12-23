package qubrit_backend.interview;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/** 전공별 면접 질문 모음. AI로 질문을 만들게 되면 이 클래스만 바꾸면 된다. */
@Component
public class InterviewQuestionBank {

	public enum Type { MAJOR, PERSONALITY, MIXED }

	// 전공 → 난이도(하, 중, 상) → 질문
	private static final Map<String, List<List<String>>> MAJOR = Map.of(
			"소프트웨어과", List.of(
			List.of(
				"변수와 상수의 차이를 설명해 주세요.",
				"배열과 리스트는 어떻게 다른가요?",
				"버전 관리를 왜 사용하나요?"),
			List.of(
				"스택과 큐의 차이와 각각의 사용 예를 말해 주세요.",
				"객체지향의 특징을 설명해 주세요.",
				"HTTP의 GET과 POST는 어떻게 다른가요?"),
			List.of(
				"데이터베이스 인덱스가 빠른 이유와 단점을 설명해 주세요.",
				"프로세스와 스레드의 차이를 설명해 주세요.",
				"REST API를 설계할 때 무엇을 고려하나요?")),
			"기계과", List.of(
			List.of(
				"기계 도면에서 정면도, 평면도, 측면도는 무엇인가요?",
				"안전 작업을 위해 착용해야 하는 보호구는 무엇인가요?",
				"버니어 캘리퍼스로 무엇을 측정하나요?"),
			List.of(
				"선반과 밀링의 차이를 설명해 주세요.",
				"공차가 왜 필요한가요?",
				"담금질과 뜨임은 어떻게 다른가요?"),
			List.of(
				"응력과 변형률의 관계를 설명해 주세요.",
				"CNC 가공에서 불량이 났을 때 어떻게 원인을 찾겠나요?",
				"베어링 종류를 고를 때 무엇을 보나요?")),
			"전자과", List.of(
			List.of(
				"저항, 콘덴서, 코일의 역할을 말해 주세요.",
				"직류와 교류는 어떻게 다른가요?",
				"옴의 법칙을 설명해 주세요."),
			List.of(
				"트랜지스터는 어떤 일을 하나요?",
				"직렬 연결과 병렬 연결의 차이를 설명해 주세요.",
				"오실로스코프로 무엇을 확인하나요?"),
			List.of(
				"마이크로컨트롤러의 인터럽트를 설명해 주세요.",
				"회로가 동작하지 않을 때 점검 순서를 말해 주세요.",
				"아날로그 신호를 디지털로 바꾸는 과정을 설명해 주세요.")),
			"전기과", List.of(
			List.of(
				"전압, 전류, 저항의 관계를 설명해 주세요.",
				"누전 차단기는 왜 필요한가요?",
				"접지를 하는 이유는 무엇인가요?"),
			List.of(
				"변압기의 원리를 설명해 주세요.",
				"단상과 3상은 어떻게 다른가요?",
				"시퀀스 제어에서 자기유지 회로란 무엇인가요?"),
			List.of(
				"역률을 개선해야 하는 이유를 설명해 주세요.",
				"전동기가 과열될 때 원인을 어떻게 찾겠나요?",
				"PLC를 사용하는 이유와 장점을 말해 주세요.")),
			"회계과", List.of(
			List.of(
				"자산, 부채, 자본의 관계를 설명해 주세요.",
				"분개란 무엇인가요?",
				"영수증 처리가 왜 중요한가요?"),
			List.of(
				"감가상각이 무엇인지 설명해 주세요.",
				"손익계산서와 재무상태표는 어떻게 다른가요?",
				"부가가치세는 어떻게 계산하나요?"),
			List.of(
				"발생주의와 현금주의의 차이를 설명해 주세요.",
				"장부가 맞지 않을 때 어떻게 확인하겠나요?",
				"유동비율로 무엇을 알 수 있나요?")),
			"조리과", List.of(
			List.of(
				"식중독을 예방하는 방법을 말해 주세요.",
				"칼을 안전하게 다루는 방법은 무엇인가요?",
				"식재료를 선입선출해야 하는 이유는 무엇인가요?"),
			List.of(
				"교차 오염이 무엇이고 어떻게 막나요?",
				"육수를 낼 때 주의할 점을 말해 주세요.",
				"HACCP이 무엇인지 설명해 주세요."),
			List.of(
				"원가율을 낮추면서 품질을 지키려면 어떻게 하겠나요?",
				"대량 조리에서 맛을 일정하게 유지하는 방법은 무엇인가요?",
				"알레르기 유발 식품을 어떻게 관리하나요?")));

	private static final List<String> PERSONALITY = List.of(
			"간단하게 자기소개를 해 주세요.",
			"우리 회사에 지원한 동기를 말해 주세요.",
			"팀 활동에서 갈등을 해결한 경험이 있나요?",
			"본인의 장점과 단점을 말해 주세요.",
			"가장 힘들었던 경험과 어떻게 극복했는지 말해 주세요.",
			"5년 뒤 어떤 모습이고 싶나요?",
			"맡은 일을 끝까지 해낸 경험을 말해 주세요.",
			"실수했을 때 어떻게 대처하나요?",
			"마지막으로 하고 싶은 말이 있나요?");

	public List<String> majors() {
		return MAJOR.keySet().stream().sorted().toList();
	}

	public boolean supports(String major) {
		return MAJOR.containsKey(major);
	}

	/** level은 0(하)~2(상). 고른 난이도가 모자라면 가까운 난이도에서 채운다. */
	public List<String> pick(String major, Type type, int level, int count) {
		List<String> technical = new ArrayList<>();
		for (int distance = 0; distance < 3; distance++) {
			for (int i = 0; i < 3; i++) {
				if (Math.abs(i - level) == distance) {
					technical.addAll(shuffled(MAJOR.get(major).get(i)));
				}
			}
		}
		List<String> personal = shuffled(PERSONALITY);
		return switch (type) {
			case MAJOR -> technical.stream().limit(count).toList();
			case PERSONALITY -> personal.stream().limit(count).toList();
			case MIXED -> {
				List<String> mixed = new ArrayList<>(technical.subList(0, count - count / 2));
				mixed.addAll(personal.subList(0, count / 2));
				yield shuffled(mixed);
			}
		};
	}

	private static List<String> shuffled(List<String> source) {
		List<String> copy = new ArrayList<>(source);
		Collections.shuffle(copy);
		return copy;
	}
}
