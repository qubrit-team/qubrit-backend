package qubrit_backend.classroom.dto;

public record RoomMember(Long userId, String nickname, boolean owner, int setCount, int examCount, int solveCount,
		boolean topCreator) {
}
