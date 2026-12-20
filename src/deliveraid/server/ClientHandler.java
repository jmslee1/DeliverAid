/*
 * File: ClientHandler.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

import deliveraid.dao.Transition;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Driver;
import deliveraid.model.JobStatus;

/**
 * Talks to one connected driver app, on its own thread. It reads one message
 * per line: first the login, then events until the driver says BYE or the
 * connection drops.
 * <p>
 * The dispatch server may also push messages to this driver from other threads
 * through {@link #send}, so sending is synchronized: two messages can never mix
 * on the wire.
 *
 * @author James Lee
 */
final class ClientHandler implements Runnable {

	/** How long a new connection has to log in, in milliseconds. */
	private static final int LOGIN_TIMEOUT_MS = 30_000;

	/** The connection to the driver app. */
	private final Socket socket;

	/** The server this handler works for. */
	private final DispatchServer server;

	/** Writes to the driver app; null until the connection is set up. */
	private PrintWriter out;

	/** The logged-in driver; null until login succeeds. */
	private volatile Driver driver;

	/**
	 * Client handler.
	 *
	 * @param socket the accepted connection
	 * @param server the server
	 */
	ClientHandler(Socket socket, DispatchServer server) {
		this.socket = socket;
		this.server = server;
	}

	/**
	 * Returns the logged-in driver, or null before login.
	 *
	 * @return the logged-in driver, or null before login
	 */
	Driver getDriver() {
		return driver;
	}

	/** Reads and answers messages until the driver leaves. */
	@Override
	public void run() {
		try (socket;
				BufferedReader in = new BufferedReader(
						new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
			synchronized (this) {
				out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8),
						true);
			}
			socket.setSoTimeout(LOGIN_TIMEOUT_MS);
			if (!logIn(in.readLine())) {
				return;
			}
			socket.setSoTimeout(0);

			String message;
			while ((message = in.readLine()) != null) {
				String[] f = Protocol.fields(message);
				if (Protocol.BYE.equals(f[0])) {
					break;
				}
				handle(f);
			}
		} catch (SocketTimeoutException e) {
			// The connection never logged in.
		} catch (IOException e) {
			// The connection dropped; the finally block cleans up.
		} finally {
			if (driver != null) {
				server.unregister(this);
			}
		}
	}

	/**
	 * Checks the first message. On success, registers this driver and sends
	 * WELCOME and the driver's open jobs; otherwise sends DENIED.
	 *
	 * @param message the first line, or null if the connection closed
	 * @return true if the driver is logged in
	 */
	private boolean logIn(String message) {
		if (message == null) {
			return false;
		}
		String[] f = Protocol.fields(message);
		try {
			Driver d = f.length == 3 && Protocol.HELLO.equals(f[0]) ? server.login(f[1], f[2]) : null;
			if (d == null) {
				send(Protocol.line(Protocol.DENIED, server.text("err.login")));
				return false;
			}
			driver = d;
			send(Protocol.line(Protocol.WELCOME, d.getName()));
			server.register(this);
			for (String job : server.jobLinesFor(d)) {
				send(job);
			}
			return true;
		} catch (SQLException e) {
			send(Protocol.line(Protocol.DENIED, server.text("err.database")));
			return false;
		}
	}

	/**
	 * Answers one message after login.
	 *
	 * @param f the message's command and fields
	 */
	private void handle(String[] f) {
		if (!Protocol.EVENT.equals(f[0]) || f.length < 3) {
			send(Protocol.line(Protocol.ERR, server.text("err.badRequest")));
			return;
		}
		try {
			int jobId = Integer.parseInt(f[1]);
			JobStatus next = JobStatus.valueOf(f[2]);
			String note = f.length > 3 ? f[3] : "";
			Transition t = server.recordEvent(driver, jobId, next, note);
			send(Protocol.line(Protocol.ACK, jobId, next));
			send(t.job().getStatus().isOpen() ? server.jobLine(t.job()) : Protocol.line(Protocol.REMOVE, jobId));
		} catch (IllegalArgumentException e) {
			send(Protocol.line(Protocol.ERR, server.text("err.badRequest")));
		} catch (DeliverAidException e) {
			send(Protocol.line(Protocol.ERR, server.text(e.getMessage())));
		} catch (SQLException e) {
			send(Protocol.line(Protocol.ERR, server.text("err.database")));
		}
	}

	/**
	 * Sends one message to the driver app. Safe to call from any thread.
	 *
	 * @param message the message, without a line ending
	 */
	synchronized void send(String message) {
		if (out != null) {
			out.println(message);
		}
	}

	/** Closes the connection; the handler's thread then finishes. */
	void close() {
		try {
			socket.close();
		} catch (IOException e) {
			// Already closed.
		}
	}
}
