package qubrit_backend.classroom.dto;

import java.time.Instant;

/** 학급에 올라온 기출/친구 문제 한 줄. ready가 false면 아직 검수(발행) 전이다. */
public record RoomSet(Long setId, String kind, String examTerm, String title, String subject, Integer grade,
		int questionCount, Integer classAverage, int solverCount, Integer dday, Integer answeredCount, boolean done,
		boolean ready, String uploaderNickname, Instant sharedAt) {
}
