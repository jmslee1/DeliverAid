/*
 * File: JobStatus.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.model;

/**
 * Lifecycle states of a delivery job, with the rule for which state may follow
 * which.
 *
 * @author James Lee
 */
public enum JobStatus {
	/** Created, waiting for a driver. */
	REQUESTED,
	/** A driver is assigned and on the way to pickup. */
	ASSIGNED,
	/** Picked up and in transit. */
	PICKED_UP,
	/** Delivered; the job is closed. */
	DELIVERED,
	/** A problem was reported; the dispatcher must reassign or cancel. */
	EXCEPTION;

	/**
	 * Returns whether a job in this state may move to the given state.
	 *
	 * @param next the proposed next state
	 * @return true if the move is allowed
	 */
	public boolean canMoveTo(JobStatus next) {
		if (next == null) {
			return false;
		}
		return switch (this) {
		case REQUESTED -> next == ASSIGNED;
		case ASSIGNED -> next == PICKED_UP || next == EXCEPTION;
		case PICKED_UP -> next == DELIVERED || next == EXCEPTION;
		case EXCEPTION -> next == ASSIGNED;
		case DELIVERED -> false;
		};
	}

	/**
	 * Returns whether the job still needs attention, that is, it is not delivered.
	 *
	 * @return true unless the job is delivered
	 */
	public boolean isOpen() {
		return this != DELIVERED;
	}
}