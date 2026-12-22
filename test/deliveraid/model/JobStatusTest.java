package deliveraid.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("JobStatus lifecycle rules")
class JobStatusTest {

	@ParameterizedTest(name = "{0} -> {1} allowed: {2}")
	@CsvSource({
			"REQUESTED, REQUESTED, false", "REQUESTED, ASSIGNED, true", "REQUESTED, PICKED_UP, false",
			"REQUESTED, DELIVERED, false", "REQUESTED, EXCEPTION, false",
			"ASSIGNED, REQUESTED, false", "ASSIGNED, ASSIGNED, false", "ASSIGNED, PICKED_UP, true",
			"ASSIGNED, DELIVERED, false", "ASSIGNED, EXCEPTION, true",
			"PICKED_UP, REQUESTED, false", "PICKED_UP, ASSIGNED, false", "PICKED_UP, PICKED_UP, false",
			"PICKED_UP, DELIVERED, true", "PICKED_UP, EXCEPTION, true",
			"DELIVERED, REQUESTED, false", "DELIVERED, ASSIGNED, false", "DELIVERED, PICKED_UP, false",
			"DELIVERED, DELIVERED, false", "DELIVERED, EXCEPTION, false",
			"EXCEPTION, REQUESTED, false", "EXCEPTION, ASSIGNED, true", "EXCEPTION, PICKED_UP, false",
			"EXCEPTION, DELIVERED, false", "EXCEPTION, EXCEPTION, false" })
	void transitionTable(JobStatus from, JobStatus to, boolean allowed) {
		assertEquals(allowed, from.canMoveTo(to));
	}

	@Test
	void noStatusCanMoveToNull() {
		for (JobStatus s : JobStatus.values()) {
			assertFalse(s.canMoveTo(null), s + " -> null");
		}
	}

	@Test
	void onlyDeliveredIsClosed() {
		for (JobStatus s : JobStatus.values()) {
			assertEquals(s != JobStatus.DELIVERED, s.isOpen(), s.name());
		}
		assertTrue(JobStatus.EXCEPTION.isOpen());
	}
}
