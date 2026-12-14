package qubrit_backend.schedule;

import java.time.LocalDate;

import jakarta.persistence.*;

@Entity
@Table(name = "exam_schedules")
public class ExamSchedule {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 50)
	private String title;

	@Column(name = "exam_date", nullable = false)
	private LocalDate date;

	// 예: 3교시
	@Column(length = 20)
	private String period;

	protected ExamSchedule() {
	}

	public ExamSchedule(Long userId, String title, LocalDate date, String period) {
		this.userId = userId;
		this.title = title;
		this.date = date;
		this.period = period;
	}

	public Long getId() { return id; }
	public Long getUserId() { return userId; }
	public String getTitle() { return title; }
	public LocalDate getDate() { return date; }
	public String getPeriod() { return period; }
}
