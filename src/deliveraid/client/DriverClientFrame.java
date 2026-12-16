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
import java.awt.Container;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SpringLayout;
import javax.swing.text.JTextComponent;

/**
 * Driver app window. Drivers log in, see their assigned jobs and report pickups,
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

	/** Action command: a different job was chosen in the job list. */
	private static final String CMD_SELECT_JOB = "selectJob";

	/** Action command: report the selected job as picked up. */
	private static final String CMD_PICKED_UP = "pickedUp";

	/** Action command: report the selected job as delivered. */
	private static final String CMD_DELIVERED = "delivered";

	/** Action command: report a problem with the selected job. */
	private static final String CMD_PROBLEM = "problem";

	/** Action command: reload the assigned jobs and temperature. */
	private static final String CMD_REFRESH = "refresh";

	/** Action command: close the app after confirming. */
	private static final String CMD_EXIT = "exit";

	/** Action command: switch to the light theme. */
	private static final String CMD_LIGHT = "light";

	/** Action command: switch to the dark theme. */
	private static final String CMD_DARK = "dark";

	/** Action command: show or hide the status bar. */
	private static final String CMD_STATUS_BAR = "statusBar";

	/** Action command: show the About dialog. */
	private static final String CMD_ABOUT = "about";

	/** Job status: assigned to this driver, not yet picked up. */
	private static final String ASSIGNED = "ASSIGNED";

	/** Job status: picked up, in transit. */
	private static final String PICKED_UP = "PICKED_UP";

	/** Job status: delivered. */
	private static final String DELIVERED = "DELIVERED";

	/** Job status: a problem was reported. */
	private static final String EXCEPTION = "EXCEPTION";

	/** Degree sign followed by C, written as an escape so the source stays ASCII. */
	private static final String DEGREES_C = "\u00B0C";

	/** Space between the form and the edges of its panel, in pixels. */
	private static final int MARGIN = 12;

	/** Vertical space between form rows, in pixels. */
	private static final int GAP = 8;

	/** Width of the label column, in pixels. */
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

	// --- Menus and toolbar --- //

	/** File > Connect: logs in with the details on the Login screen. */
	private JMenuItem connectItem;

	/** File > Disconnect: logs out and returns to the Login screen. */
	private JMenuItem disconnectItem;

	/** View > Show status bar. */
	private JCheckBoxMenuItem statusBarItem;

	/** Toolbar button: connect. */
	private JButton connectButton;

	/** Toolbar button: disconnect. */
	private JButton disconnectButton;

	/** True when the dark theme is on. */
	private boolean dark = false;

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

	// --- Job screen --- //

	/** Jobs assigned to this driver. */
	private JComboBox<String> jobBox;

	/** Status of the selected job. */
	private JLabel jobStatusLabel;

	/** Reports the selected job as picked up. */
	private JButton pickedUpButton;

	/** Reports the selected job as delivered. */
	private JButton deliveredButton;

	/** Reports a problem with the selected job. */
	private JButton problemButton;

	/** Reloads the assigned jobs and temperature. */
	private JButton refreshButton;

	/** Latest temperature reading from the cooler. */
	private JLabel temperatureLabel;

	/** Allowed temperature range for the selected job. */
	private JLabel rangeLabel;

	/** Status of each assigned job, by job name, in list order. Offline sample data. */
	private final transient Map<String, String> jobStatuses = new LinkedHashMap<>();

	/** Generates sample temperature readings while offline. */
	private final Random random = new Random();

	/**
	 * Creates the driver window and builds its layout.
	 */
	public DriverClientFrame() {
		super("DeliverAid Driver");

		setJMenuBar(buildMenuBar());

		JPanel top = new JPanel(new BorderLayout());
		top.add(buildToolBar(), BorderLayout.NORTH);
		top.add(buildHeader(), BorderLayout.CENTER);

		JPanel root = new JPanel(new BorderLayout());
		root.add(top, BorderLayout.NORTH);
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
		setConnected(false);
		applyTheme();
	}

	/**
	 * Builds the menu bar: File (Connect, Disconnect, Exit), View (Light, Dark,
	 * Show status bar) and Help (About).
	 *
	 * @return the menu bar
	 */
	private JMenuBar buildMenuBar() {
		JMenu fileMenu = new JMenu("File");
		fileMenu.setMnemonic(KeyEvent.VK_F);
		connectItem = menuItem("Connect", CMD_LOGIN);
		disconnectItem = menuItem("Disconnect", CMD_LOGOUT);
		JMenuItem exitItem = menuItem("Exit", CMD_EXIT);
		exitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
		fileMenu.add(connectItem);
		fileMenu.add(disconnectItem);
		fileMenu.addSeparator();
		fileMenu.add(exitItem);

		JMenu viewMenu = new JMenu("View");
		viewMenu.setMnemonic(KeyEvent.VK_V);
		JRadioButtonMenuItem lightItem = new JRadioButtonMenuItem("Light", true);
		lightItem.setActionCommand(CMD_LIGHT);
		lightItem.addActionListener(this);
		JRadioButtonMenuItem darkItem = new JRadioButtonMenuItem("Dark");
		darkItem.setActionCommand(CMD_DARK);
		darkItem.addActionListener(this);
		ButtonGroup themeGroup = new ButtonGroup();
		themeGroup.add(lightItem);
		themeGroup.add(darkItem);
		statusBarItem = new JCheckBoxMenuItem("Show status bar", true);
		statusBarItem.setActionCommand(CMD_STATUS_BAR);
		statusBarItem.addActionListener(this);
		viewMenu.add(lightItem);
		viewMenu.add(darkItem);
		viewMenu.addSeparator();
		viewMenu.add(statusBarItem);

		JMenu helpMenu = new JMenu("Help");
		helpMenu.setMnemonic(KeyEvent.VK_H);
		helpMenu.add(menuItem("About", CMD_ABOUT));

		JMenuBar bar = new JMenuBar();
		bar.add(fileMenu);
		bar.add(viewMenu);
		bar.add(helpMenu);
		return bar;
	}

	/**
	 * Creates a menu item wired to actionPerformed.
	 *
	 * @param text    item text
	 * @param command action command
	 * @return the menu item
	 */
	private JMenuItem menuItem(String text, String command) {
		JMenuItem item = new JMenuItem(text);
		item.setActionCommand(command);
		item.addActionListener(this);
		return item;
	}

	/**
	 * Builds the toolbar with Connect and Disconnect buttons. The toolbar is
	 * fixed in place.
	 *
	 * @return the toolbar
	 */
	private JToolBar buildToolBar() {
		connectButton = new JButton("Connect");
		connectButton.setActionCommand(CMD_LOGIN);
		connectButton.addActionListener(this);
		disconnectButton = new JButton("Disconnect");
		disconnectButton.setActionCommand(CMD_LOGOUT);
		disconnectButton.addActionListener(this);

		JToolBar toolBar = new JToolBar();
		toolBar.setFloatable(false);
		toolBar.add(connectButton);
		toolBar.add(disconnectButton);
		return toolBar;
	}

	/**
	 * Enables Connect or Disconnect in the menu and toolbar to match the login
	 * state.
	 *
	 * @param connected true once the driver has logged in
	 */
	private void setConnected(boolean connected) {
		connectItem.setEnabled(!connected);
		connectButton.setEnabled(!connected);
		disconnectItem.setEnabled(connected);
		disconnectButton.setEnabled(connected);
	}

	/** Applies the light or dark colours to every component in the window. */
	private void applyTheme() {
		Color background = dark ? new Color(0x2B2B2B) : new Color(0xEEEEEE);
		Color fieldBackground = dark ? new Color(0x3C3F41) : Color.WHITE;
		Color text = dark ? new Color(0xE0E0E0) : Color.BLACK;
		applyColors(getContentPane(), background, fieldBackground, text);
		repaint();
	}

	/**
	 * Sets colours on a component and, if it holds others, on each of them.
	 *
	 * @param c               the component
	 * @param background      panel and label background
	 * @param fieldBackground text field and list background
	 * @param text            text colour
	 */
	private void applyColors(Component c, Color background, Color fieldBackground, Color text) {
		if (c instanceof JTextComponent field) {
			field.setBackground(fieldBackground);
			field.setForeground(text);
			field.setCaretColor(text);
		} else if (c instanceof JComboBox<?> box) {
			box.setBackground(fieldBackground);
			box.setForeground(text);
		} else if (c instanceof JPanel || c instanceof JLabel || c instanceof JToolBar
				|| c instanceof JCheckBox) {
			c.setBackground(background);
			c.setForeground(text);
		}
		if (c instanceof Container container) {
			for (Component child : container.getComponents()) {
				applyColors(child, background, fieldBackground, text);
			}
		}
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
	 * Places one label and field row in a SpringLayout form. The field starts
	 * after a fixed-width label column and stretches to the panel's right edge;
	 * the label is centred vertically on the field.
	 *
	 * @param layout the form's SpringLayout
	 * @param form   the form panel
	 * @param label  the row's label
	 * @param field  the row's input control
	 * @param above  the field of the previous row, or null for the first row
	 */
	private void placeRow(SpringLayout layout, JPanel form, JLabel label, Component field,
			Component above) {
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
			JOptionPane.showMessageDialog(this, "Driver ID must be a number.", "Log in",
					JOptionPane.WARNING_MESSAGE);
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
		loadSampleJobs();
		setConnected(true);
		showCard(JOB_CARD, "Logged in as driver " + idText + " (offline)");
	}

	/**
	 * Builds the Job screen: the assigned-job list and status at the top, four
	 * large action buttons in a 2 x 2 grid, and the temperature readout and Log
	 * out button at the bottom.
	 *
	 * @return the Job card
	 */
	private JPanel buildJobCard() {
		// ---- Top: job list and status ----
		jobBox = new JComboBox<>();
		jobBox.setActionCommand(CMD_SELECT_JOB);
		jobBox.addActionListener(this);

		jobStatusLabel = new JLabel("Status: -");
		jobStatusLabel.setFont(jobStatusLabel.getFont().deriveFont(Font.BOLD));

		JPanel top = new JPanel(new BorderLayout(0, GAP));
		top.setBorder(BorderFactory.createEmptyBorder(MARGIN, MARGIN, 0, MARGIN));
		top.add(new JLabel("Assigned job:"), BorderLayout.NORTH);
		top.add(jobBox, BorderLayout.CENTER);
		top.add(jobStatusLabel, BorderLayout.SOUTH);

		// ---- Centre: action buttons ----
		pickedUpButton = bigButton("Picked up", CMD_PICKED_UP);
		deliveredButton = bigButton("Delivered", CMD_DELIVERED);
		problemButton = bigButton("Report problem", CMD_PROBLEM);
		refreshButton = bigButton("Refresh", CMD_REFRESH);

		JPanel buttons = new JPanel(new GridLayout(2, 2, GAP, GAP));
		buttons.setBorder(BorderFactory.createEmptyBorder(MARGIN, MARGIN, MARGIN, MARGIN));
		buttons.add(pickedUpButton);
		buttons.add(deliveredButton);
		buttons.add(problemButton);
		buttons.add(refreshButton);

		// ---- Bottom: temperature readout and Log out ----
		temperatureLabel = new JLabel("-");
		temperatureLabel.setFont(temperatureLabel.getFont().deriveFont(Font.BOLD, 16f));
		rangeLabel = new JLabel();

		JPanel tempRow = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 0));
		tempRow.add(new JLabel("Temperature:"));
		tempRow.add(temperatureLabel);
		tempRow.add(rangeLabel);

		JButton logoutButton = new JButton("Log out");
		logoutButton.setActionCommand(CMD_LOGOUT);
		logoutButton.addActionListener(this);

		JPanel bottom = new JPanel(new BorderLayout());
		bottom.setBorder(BorderFactory.createEmptyBorder(0, MARGIN - 4, MARGIN, MARGIN));
		bottom.add(tempRow, BorderLayout.WEST);
		bottom.add(logoutButton, BorderLayout.EAST);

		JPanel card = new JPanel(new BorderLayout());
		card.add(top, BorderLayout.NORTH);
		card.add(buttons, BorderLayout.CENTER);
		card.add(bottom, BorderLayout.SOUTH);
		return card;
	}

	/**
	 * Creates a large action button for the Job screen.
	 *
	 * @param text    button text
	 * @param command action command sent to actionPerformed
	 * @return the button
	 */
	private JButton bigButton(String text, String command) {
		JButton button = new JButton(text);
		button.setFont(button.getFont().deriveFont(Font.BOLD, 16f));
		button.setActionCommand(command);
		button.addActionListener(this);
		return button;
	}

	/**
	 * Fills the job list with sample jobs while the app is offline.
	 */
	private void loadSampleJobs() {
		jobStatuses.clear();
		jobStatuses.put("J-104  Clinic A to Main lab", ASSIGNED);
		jobStatuses.put("J-107  Pharmacy to Clinic B", ASSIGNED);
		jobStatuses.put("J-111  Main lab to Clinic A", PICKED_UP);

		jobBox.removeAllItems();
		for (String job : jobStatuses.keySet()) {
			jobBox.addItem(job);
		}
		readTemperature();
		updateJobScreen();
	}

	/**
	 * Shows the selected job's status and enables only the actions that are
	 * allowed from that status.
	 */
	private void updateJobScreen() {
		String job = (String) jobBox.getSelectedItem();
		String status = job == null ? null : jobStatuses.get(job);

		jobStatusLabel.setText("Status: " + (status == null ? "-" : status));
		pickedUpButton.setEnabled(ASSIGNED.equals(status));
		deliveredButton.setEnabled(PICKED_UP.equals(status));
		problemButton.setEnabled(ASSIGNED.equals(status) || PICKED_UP.equals(status));
		rangeLabel.setText(job == null ? "" : "(allowed 2 to 8 " + DEGREES_C + ")");
	}

	/**
	 * Sets a new sample temperature reading while the app is offline.
	 */
	private void readTemperature() {
		double celsius = 3 + random.nextDouble() * 4;
		temperatureLabel.setText(String.format("%.1f %s", celsius, DEGREES_C));
	}

	/**
	 * Changes the selected job's status and reports it in the status bar.
	 *
	 * @param newStatus the job's new status
	 * @param message   status bar text, e.g. "picked up"
	 */
	private void setJobStatus(String newStatus, String message) {
		String job = (String) jobBox.getSelectedItem();
		if (job == null) {
			return;
		}
		jobStatuses.put(job, newStatus);
		updateJobScreen();
		statusLabel.setText(jobId(job) + " " + message + " (offline)");
	}

	/**
	 * Asks the driver to describe a problem, then marks the selected job.
	 */
	private void reportProblem() {
		String job = (String) jobBox.getSelectedItem();
		if (job == null) {
			return;
		}
		String note = JOptionPane.showInputDialog(this, "Describe the problem with " + jobId(job) + ":",
				"Report problem", JOptionPane.WARNING_MESSAGE);
		if (note == null || note.isBlank()) {
			return;
		}
		setJobStatus(EXCEPTION, "problem reported: " + note.trim());
	}

	/**
	 * Returns the job ID part of a job list entry, e.g. "J-104".
	 *
	 * @param job a job list entry
	 * @return the job ID
	 */
	private String jobId(String job) {
		return job.split("\\s+")[0];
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
	 * Handles every button and menu item in the window. Each control sets an
	 * action command; this method branches on it.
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
			jobBox.removeAllItems();
			setConnected(false);
			showCard(LOGIN_CARD, "Not connected");
		}
		case CMD_EXIT -> confirmExit();
		case CMD_LIGHT -> {
			dark = false;
			applyTheme();
		}
		case CMD_DARK -> {
			dark = true;
			applyTheme();
		}
		case CMD_STATUS_BAR -> statusBar.setVisible(statusBarItem.isSelected());
		case CMD_ABOUT -> JOptionPane.showMessageDialog(this,
				"DeliverAid Driver\nReports pickups, deliveries and problems to the dispatcher.\nBy James Lee",
				"About", JOptionPane.INFORMATION_MESSAGE);
		case CMD_SELECT_JOB -> updateJobScreen();
		case CMD_PICKED_UP -> setJobStatus(PICKED_UP, "picked up");
		case CMD_DELIVERED -> setJobStatus(DELIVERED, "delivered");
		case CMD_PROBLEM -> reportProblem();
		case CMD_REFRESH -> {
			readTemperature();
			statusLabel.setText("Refreshed (offline)");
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
