package qubrit_backend.classroom;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class ClassroomErrors {

	private ClassroomErrors() {
	}

	static ResponseStatusException notFound(String message) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
	}

	static ResponseStatusException gone(String message) {
		return new ResponseStatusException(HttpStatus.GONE, message);
	}

	static ResponseStatusException forbidden(String message) {
		return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
	}

	static ResponseStatusException conflict(String message) {
		return new ResponseStatusException(HttpStatus.CONFLICT, message);
	}
}
