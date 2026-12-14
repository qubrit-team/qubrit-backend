package qubrit_backend.interview;

import jakarta.persistence.*;

@Entity
@Table(name = "interview_answers")
public class InterviewAnswer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "interview_id")
	private Interview interview;

	@Column(nullable = false)
	private int position;

	@Column(nullable = false, length = 300)
	private String question;

	@Column(length = 3000)
	private String answer;

	private Integer seconds;

	protected InterviewAnswer() {
	}

	InterviewAnswer(Interview interview, int position, String question) {
		this.interview = interview;
		this.position = position;
		this.question = question;
	}

	public void write(String answer, Integer seconds) {
		this.answer = answer;
		this.seconds = seconds;
	}

	public int getPosition() { return position; }
	public String getQuestion() { return question; }
	public String getAnswer() { return answer; }
	public Integer getSeconds() { return seconds; }
}
