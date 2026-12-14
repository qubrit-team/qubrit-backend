package qubrit_backend.interview;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "interviews")
public class Interview {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 40)
	private String major;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private InterviewQuestionBank.Type type;

	@Column(nullable = false)
	private int level;

	@Column(name = "seconds_per_question", nullable = false)
	private int secondsPerQuestion;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "finished_at")
	private Instant finishedAt;

	@OneToMany(mappedBy = "interview", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("position ASC")
	private List<InterviewAnswer> answers = new ArrayList<>();

	protected Interview() {
	}

	public Interview(Long userId, String major, InterviewQuestionBank.Type type, int level, int secondsPerQuestion) {
		this.userId = userId;
		this.major = major;
		this.type = type;
		this.level = level;
		this.secondsPerQuestion = secondsPerQuestion;
	}

	public void ask(String question) {
		answers.add(new InterviewAnswer(this, answers.size() + 1, question));
	}

	public void finish() {
		if (finishedAt == null) {
			finishedAt = Instant.now();
		}
	}

	public Long getId() { return id; }
	public Long getUserId() { return userId; }
	public String getMajor() { return major; }
	public InterviewQuestionBank.Type getType() { return type; }
	public int getLevel() { return level; }
	public int getSecondsPerQuestion() { return secondsPerQuestion; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getFinishedAt() { return finishedAt; }
	public List<InterviewAnswer> getAnswers() { return answers; }
}
