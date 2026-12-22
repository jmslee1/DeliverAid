package deliveraid.server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Protocol: message encoding")
class ProtocolTest {

	@Test
	void fieldsAreJoinedWithTabs() {
		assertEquals("HELLO\t1\t1234", Protocol.line(Protocol.HELLO, 1, "1234"));
	}

	@Test
	void nullFieldsBecomeEmpty() {
		assertEquals("EVENT\t101\tPICKED_UP\t", Protocol.line(Protocol.EVENT, 101, "PICKED_UP", null));
	}

	@Test
	void tabsAndLineBreaksInsideAFieldAreReplaced() {
		assertEquals("EVENT\t101\tDELIVERED\tleft at  front desk", Protocol.line(Protocol.EVENT, 101, "DELIVERED",
				"left at\t\nfront desk"));
	}

	@Test
	void fieldsKeepTrailingEmptyValues() {
		assertArrayEquals(new String[] { "EVENT", "101", "PICKED_UP", "" },
				Protocol.fields("EVENT\t101\tPICKED_UP\t"));
	}

	@Test
	void lineAndFieldsRoundTrip() {
		String msg = Protocol.line(Protocol.TELEMETRY, 1, 101, 9.6);
		assertArrayEquals(new String[] { "TELEMETRY", "1", "101", "9.6" }, Protocol.fields(msg));
	}
}
