/*
 * File: DriverScore.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

/**
 * One line of the driver ranking.
 *
 * @param driverId          the driver's ID
 * @param name              the driver's name
 * @param onTimeDeliveries  deliveries made by their drop-off deadline
 * @param totalDeliveries   all deliveries made
 */
public record DriverScore(int driverId, String name, int onTimeDeliveries, int totalDeliveries) {
}
