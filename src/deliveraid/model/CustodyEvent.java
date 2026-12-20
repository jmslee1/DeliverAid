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

	/**
	 * Returns the event's ID, assigned by the database.
	 *
	 * @return the event's ID, assigned by the database
	 */
	public int getId() {
		return id;
	}

	/**
	 * Sets the event's ID, assigned by the database.
	 *
	 * @param id the event's ID, assigned by the database
	 */
	public void setId(int id) {
		this.id = id;
	}

	/**
	 * Returns the ID of the job this event belongs to.
	 *
	 * @return the ID of the job this event belongs to
	 */
	public int getJobId() {
		return jobId;
	}

	/**
	 * Sets the ID of the job this event belongs to.
	 *
	 * @param jobId the ID of the job this event belongs to
	 */
	public void setJobId(int jobId) {
		this.jobId = jobId;
	}

	/**
	 * Returns the event type, e.g. ASSIGNED or PICKED_UP.
	 *
	 * @return the event type, e.g. ASSIGNED or PICKED_UP
	 */
	public String getType() {
		return type;
	}

	/**
	 * Sets the event type, e.g. ASSIGNED or PICKED_UP.
	 *
	 * @param type the event type, e.g. ASSIGNED or PICKED_UP
	 */
	public void setType(String type) {
		this.type = type;
	}

	/**
	 * Returns when the event happened.
	 *
	 * @return when the event happened
	 */
	public LocalDateTime getTime() {
		return time;
	}

	/**
	 * Sets when the event happened.
	 *
	 * @param time when the event happened
	 */
	public void setTime(LocalDateTime time) {
		this.time = time;
	}

	/**
	 * Returns who recorded the event: the dispatcher or the driver's name.
	 *
	 * @return who recorded the event: the dispatcher or the driver's name
	 */
	public String getActor() {
		return actor;
	}

	/**
	 * Sets who recorded the event: the dispatcher or the driver's name.
	 *
	 * @param actor who recorded the event: the dispatcher or the driver's name
	 */
	public void setActor(String actor) {
		this.actor = actor;
	}

	/**
	 * Returns a free-text note, possibly empty.
	 *
	 * @return a free-text note, possibly empty
	 */
	public String getNote() {
		return note;
	}

	/**
	 * Sets a free-text note, possibly empty.
	 *
	 * @param note a free-text note, possibly empty
	 */
	public void setNote(String note) {
		this.note = note;
	}

	@Override
	public String toString() {
		return time + " " + type + " (" + actor + ")";
	}
}
