package qubrit_backend.schedule;

import java.time.LocalDate;

public record ScheduleDto(Long id, String title, LocalDate date, String period, int dday) {
}
