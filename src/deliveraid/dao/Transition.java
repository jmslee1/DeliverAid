/*
 * File: Transition.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import deliveraid.model.CustodyEvent;
import deliveraid.model.Job;

/**
 * Result of a change to a job's status: the job as it now stands and the
 * custody event written in the same transaction.
 *
 * @param job   the updated job
 * @param event the custody event recorded for the change
 */
public record Transition(Job job, CustodyEvent event) {
}
