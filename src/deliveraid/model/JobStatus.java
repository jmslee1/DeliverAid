package deliveraid.model;

/**
 * Lifecycle states of a delivery job.
 * @author James Lee
 */

public enum JobStatus {
	REQUESTED, ASSIGNED, PICKED_UP, DELIVERED, EXCEPTION
}
