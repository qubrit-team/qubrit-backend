package qubrit_backend.study;

import java.util.List;

public record WrongNoteSummary(long unresolved, long resolvedThisWeek, long repeated, List<SubjectCount> subjects) {

	public record SubjectCount(String subject, long count) {
	}
}
