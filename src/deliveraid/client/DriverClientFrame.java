/*
 * File: DriverClientFrame.java
 * Project: DeliverAid
 * Author: James Lee
 */

package deliveraid.client;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

/**
 * Driver window. Drivers log in, see their assigned jobs and report pickups,
 * deliveries and problems. The window has a header, a card area that switches
 * between the Login and Job screens, and a status bar.
 *
 * @author James Lee
 */
public final class DriverClientFrame extends JFrame implements ActionListener {

	private static final long serialVersionUID = 1L;

	/** Card name of the Login screen. */
	private static final String LOGIN_CARD = "login";

	/** Card name of the Job screen. */
	private static final String JOB_CARD = "job";

	/** Action command: log in and show the Job screen. */
	private static final String CMD_LOGIN = "login";

	/** Action command: log out and show the Login screen. */
	private static final String CMD_LOGOUT = "logout";

	/** Space between the form and the edges of its panel. */
	private static final int MARGIN = 12;

	/** Vertical space between form rows. */
	private static final int GAP = 8;

	/** Width of the label column. */
	private static final int LABEL_WIDTH = 110;

	/** Layout that shows one card (screen) at a time. */
	private final CardLayout cards = new CardLayout();

	/** Panel holding the Login and Job cards. */
	private final JPanel cardPanel = new JPanel(cards);

	/** Title text at the top of the window. */
	private JLabel headerLabel;

	/** Status text at the bottom of the window. */
	private JLabel statusLabel;

	/** Panel at the bottom of the window holding the status text. */
	private JPanel statusBar;

	// --- Login screen --- //

	/** Driver ID input, as set by the dispatcher. */
	private JTextField driverIdField;

	/** Driver PIN input; characters are hidden. */
	private JPasswordField pinField;

	/** Server host name or IP address. */
	private JTextField hostField;

	/** Server port number. */
	private JSpinner portSpinner;

	/** Shows how much of the login form is filled in (0 to 100). */
	private JProgressBar loginProgress;

	/** Logs in with the details in the form. */
	private JButton loginButton;

	/**
	 * Creates the driver window and builds its layout.
	 */
	public DriverClientFrame() {
		super("DeliverAid Driver");

		JPanel root = new JPanel(new BorderLayout());
		root.add(buildHeader(), BorderLayout.NORTH);
		root.add(buildCards(), BorderLayout.CENTER);
		root.add(buildStatusBar(), BorderLayout.SOUTH);
		setContentPane(root);

		setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				confirmExit();
			}
		});

		setSize(480, 560);
		setMinimumSize(new Dimension(380, 420));
		setLocationRelativeTo(null);

		showCard(LOGIN_CARD, "Not connected");
	}

	/**
	 * Builds the header with the window title.
	 *
	 * @return the header panel
	 */
	private JPanel buildHeader() {
		headerLabel = new JLabel("DeliverAid Driver");
		headerLabel.setFont(headerLabel.getFont().deriveFont(Font.BOLD, 18f));

		JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
		header.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		header.add(headerLabel);
		return header;
	}

	/**
	 * Builds the card area with the Login and Job screens.
	 *
	 * @return the card panel
	 */
	private JPanel buildCards() {
		cardPanel.add(buildLoginCard(), LOGIN_CARD);
		cardPanel.add(buildJobCard(), JOB_CARD);
		return cardPanel;
	}

	/**
	 * Builds the Login screen: a form laid out with SpringLayout, with labels in a
	 * fixed-width column and fields that stretch to the right edge.
	 *
	 * @return the Login card
	 */
	private JPanel buildLoginCard() {
		JLabel idLabel = new JLabel("Driver ID:");
		JLabel pinLabel = new JLabel("PIN:");
		JLabel hostLabel = new JLabel("Server host:");
		JLabel portLabel = new JLabel("Server port:");
		JLabel progressLabel = new JLabel("Completeness:");

		driverIdField = new JTextField(10);
		pinField = new JPasswordField(10);
		hostField = new JTextField("localhost", 10);
		portSpinner = new JSpinner(new SpinnerNumberModel(5050, 1024, 65535, 1));
		portSpinner.setEditor(new JSpinner.NumberEditor(portSpinner, "#"));
		loginProgress = new JProgressBar(0, 100);
		loginProgress.setStringPainted(true);

		loginButton = new JButton("Log in");
		loginButton.setActionCommand(CMD_LOGIN);
		loginButton.addActionListener(this);

		FocusAdapter progressUpdater = new FocusAdapter() {
			@Override
			public void focusLost(FocusEvent e) {
				updateLoginProgress();
			}
		};
		driverIdField.addFocusListener(progressUpdater);
		pinField.addFocusListener(progressUpdater);
		hostField.addFocusListener(progressUpdater);

		SpringLayout layout = new SpringLayout();
		JPanel form = new JPanel(layout);

		// Every component is added before any constraint is set.
		form.add(idLabel);
		form.add(driverIdField);
		form.add(pinLabel);
		form.add(pinField);
		form.add(hostLabel);
		form.add(hostField);
		form.add(portLabel);
		form.add(portSpinner);
		form.add(progressLabel);
		form.add(loginProgress);
		form.add(loginButton);

		placeRow(layout, form, idLabel, driverIdField, null);
		placeRow(layout, form, pinLabel, pinField, driverIdField);
		placeRow(layout, form, hostLabel, hostField, pinField);
		placeRow(layout, form, portLabel, portSpinner, hostField);
		placeRow(layout, form, progressLabel, loginProgress, portSpinner);

		layout.putConstraint(SpringLayout.NORTH, loginButton, GAP, SpringLayout.SOUTH, loginProgress);
		layout.putConstraint(SpringLayout.EAST, loginButton, -MARGIN, SpringLayout.EAST, form);

		layout.putConstraint(SpringLayout.SOUTH, form, MARGIN, SpringLayout.SOUTH, loginButton);

		updateLoginProgress();

		JPanel card = new JPanel(new BorderLayout());
		card.add(form, BorderLayout.NORTH);
		return card;
	}

	/**
	 * Places one label and field row in a SpringLayout form. The field starts after
	 * a fixed-width label column and stretches to the panel's right edge; the label
	 * is centred vertically on the field.
	 *
	 * @param layout the form's SpringLayout
	 * @param form   the form panel
	 * @param label  the row's label
	 * @param field  the row's input control
	 * @param above  the field of the previous row, or null for the first row
	 */
	private void placeRow(SpringLayout layout, JPanel form, JLabel label, Component field, Component above) {
		if (above == null) {
			layout.putConstraint(SpringLayout.NORTH, field, MARGIN, SpringLayout.NORTH, form);
		} else {
			layout.putConstraint(SpringLayout.NORTH, field, GAP, SpringLayout.SOUTH, above);
		}
		layout.putConstraint(SpringLayout.WEST, field, MARGIN + LABEL_WIDTH, SpringLayout.WEST, form);
		layout.putConstraint(SpringLayout.EAST, field, -MARGIN, SpringLayout.EAST, form);

		layout.putConstraint(SpringLayout.WEST, label, MARGIN, SpringLayout.WEST, form);
		layout.putConstraint(SpringLayout.VERTICAL_CENTER, label, 0, SpringLayout.VERTICAL_CENTER, field);
	}

	/**
	 * Sets the login completeness bar from how many of the driver ID, PIN and host
	 * fields are filled in. The port always has a value.
	 */
	private void updateLoginProgress() {
		int filled = 0;
		if (!driverIdField.getText().isBlank()) {
			filled++;
		}
		if (pinField.getPassword().length > 0) {
			filled++;
		}
		if (!hostField.getText().isBlank()) {
			filled++;
		}
		loginProgress.setValue(filled * 100 / 3);
	}

	/**
	 * Checks the login form and, if it is valid, shows the Job screen.
	 */
	private void logIn() {
		updateLoginProgress();
		String idText = driverIdField.getText().trim();
		if (!idText.matches("\\d+")) {
			JOptionPane.showMessageDialog(this, "Driver ID must be a number.", "Log in", JOptionPane.WARNING_MESSAGE);
			driverIdField.requestFocusInWindow();
			return;
		}
		if (pinField.getPassword().length == 0) {
			JOptionPane.showMessageDialog(this, "Enter your PIN.", "Log in", JOptionPane.WARNING_MESSAGE);
			pinField.requestFocusInWindow();
			return;
		}
		if (hostField.getText().isBlank()) {
			JOptionPane.showMessageDialog(this, "Enter the server host.", "Log in", JOptionPane.WARNING_MESSAGE);
			hostField.requestFocusInWindow();
			return;
		}
		showCard(JOB_CARD, "Logged in as driver " + idText + " (offline)");
	}

	/**
	 * Builds the Job screen.
	 *
	 * @return the Job card
	 */
	private JPanel buildJobCard() {
		JLabel label = new JLabel("Job screen", SwingConstants.CENTER);

		JButton logoutButton = new JButton("Log out");
		logoutButton.setActionCommand(CMD_LOGOUT);
		logoutButton.addActionListener(this);

		JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
		buttonRow.add(logoutButton);

		JPanel card = new JPanel(new BorderLayout());
		card.add(label, BorderLayout.CENTER);
		card.add(buttonRow, BorderLayout.SOUTH);
		return card;
	}

	/**
	 * Builds the status bar.
	 *
	 * @return the status bar panel
	 */
	private JPanel buildStatusBar() {
		statusLabel = new JLabel();
		statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
		statusBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY));
		statusBar.add(statusLabel);
		return statusBar;
	}

	/**
	 * Shows a card and updates the status text.
	 *
	 * @param cardName LOGIN_CARD or JOB_CARD
	 * @param status   text for the status bar
	 */
	private void showCard(String cardName, String status) {
		cards.show(cardPanel, cardName);
		statusLabel.setText(status);
	}

	/**
	 * Asks the driver to confirm before closing the window.
	 */
	private void confirmExit() {
		int answer = JOptionPane.showConfirmDialog(this, "Exit DeliverAid Driver?", "Confirm exit",
				JOptionPane.YES_NO_OPTION);
		if (answer == JOptionPane.YES_OPTION) {
			dispose();
			System.exit(0);
		}
	}

	/**
	 * Handles every button and menu item in the window. Each control sets an action
	 * command; this method branches on it.
	 *
	 * @param e the action event
	 */
	@Override
	public void actionPerformed(ActionEvent e) {
		switch (e.getActionCommand()) {
		case CMD_LOGIN -> logIn();
		case CMD_LOGOUT -> {
			pinField.setText("");
			updateLoginProgress();
			showCard(LOGIN_CARD, "Not connected");
		}
		default -> System.err.println("Unknown command: " + e.getActionCommand());
		}
	}

	/**
	 * Starts the driver app. The window is created on the Swing event thread.
	 *
	 * @param args not used
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(() -> new DriverClientFrame().setVisible(true));
	}
}