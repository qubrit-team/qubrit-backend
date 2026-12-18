package qubrit_backend.study;

import jakarta.validation.constraints.Size;

public record MemoRequest(@Size(max = 300) String memo) {
}
