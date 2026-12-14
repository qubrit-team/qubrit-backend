package qubrit_backend.classroom.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;

/** type: EXAMS(새 기출), FRIEND_SET(친구가 만든 문제), WEEKLY_AVERAGE(이번 주 반 평균) */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FeedItem(String type, Instant at, Long setId, String nickname, String title, String subject,
		Integer count, Integer average, Integer delta) {
}
