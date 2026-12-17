package qubrit_backend.report;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportRequest(@NotNull ReportTarget targetType, @NotNull Long targetId, @NotNull ReportReason reason,
		@Size(max = 500) String description) {
}
