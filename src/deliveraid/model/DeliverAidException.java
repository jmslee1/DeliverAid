package deliveraid.model;

/**
 * Checked exception for DeliverAid errors.
 * @author James Lee
 */
public class DeliverAidException extends Exception {

	private static final long serialVersionUID = 1L;

	/** Error code identifying the kind of failure. */
	private final int code;

	/**
	 * Creates an exception with a message and an error code.
	 *
	 * @param message description of the error, shown to the user
	 * @param code    error code identifying the kind of failure
	 */
	public DeliverAidException(String message, int code) {
		super(message);
		this.code = code;
	}

	/**
	 * Returns the error code.
	 *
	 * @return the error code
	 */
	public int getCode() {
		return code;
	}
}