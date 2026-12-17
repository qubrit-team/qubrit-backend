package qubrit_backend.quiz.dto;

import java.util.List;

import qubrit_backend.ai.Difficulty;
import qubrit_backend.quiz.domain.QuestionType;

/** 검색 화면의 필터. 값이 없으면 걸지 않는다. */
public record SearchFilter(String department, Integer grade, List<Difficulty> difficulty, Integer minTrust,
		List<QuestionType> type, List<String> tag, Boolean excludeSolved) {
}
