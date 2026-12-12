package deliveraid.model;

import java.time.LocalDateTime;

/**
 * Records one step in a job's chain of custody.
 *
 * @author James Lee
 */
public class CustodyEvent {
	private int id;
	private int jobId;
	private String type;
	private LocalDateTime time;
	private String actor;
	private String note;

	/**
	 * Creates an empty custody event.
	 */
	public CustodyEvent() {
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getJobId() {
		return jobId;
	}

	public void setJobId(int jobId) {
		this.jobId = jobId;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public LocalDateTime getTime() {
		return time;
	}

	public void setTime(LocalDateTime time) {
		this.time = time;
	}

	public String getActor() {
		return actor;
	}

	public void setActor(String actor) {
		this.actor = actor;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	@Override
	public String toString() {
		return time + " " + type + " (" + actor + ")";
	}
}
