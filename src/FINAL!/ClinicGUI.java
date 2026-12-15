import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;
import java.io.IOException;

public class ClinicGUI extends JFrame {
    private static final Color MAROON = new Color(108, 18, 39);
    private static final Color LIGHT_GRAY = new Color(242, 242, 244);
    private static final Color MID_GRAY = new Color(220, 220, 224);

    private final QueueManager queueManager = new QueueManager();
    private final WaitingRoomMonitor monitor = new WaitingRoomMonitor(5);
    private final Nurse nurse = new Nurse("S-001", "Ana");
    private final Doctor doctor = new Doctor("S-002", "Dr. Ben");
    private final CsvDataStore dataStore = new CsvDataStore();

    private int patientCount;
    private final JLabel totalValue = new JLabel("0");
    private final JLabel waitingValue = new JLabel("0");
    private final JLabel capacityValue = new JLabel("0 / 10");
    private JPanel waitingRoomCard;
    private JLabel patientOccupancyValue;
    private JPanel patientOccupancyCard;
    private final JLabel activeValue = new JLabel("No active patient");
    private final JLabel notice = new JLabel("Welcome to QueueLess Clinic.");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Queue #", "Patient ID", "Patient Name", "Type", "Status", "Position"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    public ClinicGUI() {
        super("QueueLess Clinic System");
        loadData();
        buildInterface();
        refreshDashboard();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 680);
        setMinimumSize(new Dimension(850, 560));
        setLocationRelativeTo(null);
    }


    private final java.awt.CardLayout pageLayout = new java.awt.CardLayout();
    private JPanel pagePanel;

    private void buildInterface() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(LIGHT_GRAY);
        setContentPane(root);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MAROON);
        header.setBorder(new EmptyBorder(18, 26, 18, 26));
        JLabel title = new JLabel("QueueLess Clinic");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        JLabel subtitle = new JLabel("PATIENT QUEUE MANAGEMENT SYSTEM");
        subtitle.setForeground(new Color(238, 220, 225));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        pagePanel = new JPanel(pageLayout);
        pagePanel.setBackground(LIGHT_GRAY);
        root.add(pagePanel, BorderLayout.CENTER);

        pagePanel.add(buildMainMenu(), "home");
        pagePanel.add(buildPatientMenu(), "patient");
        pagePanel.add(buildStaffMenu(), "staff");

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(9, 22, 9, 22));
        notice.setForeground(new Color(85, 85, 90));
        notice.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footer.add(notice, BorderLayout.CENTER);
        JLabel capacity = new JLabel("Queue capacity: 10   •   Alert threshold: above 5");
        capacity.setForeground(new Color(110, 110, 115));
        capacity.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(capacity, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);
    }

    private JPanel pageContainer() {
        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setBackground(LIGHT_GRAY);
        panel.setBorder(new EmptyBorder(24, 28, 24, 28));
        return panel;
    }

    private JPanel buildMainMenu() {
        JPanel page = pageContainer();
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Welcome to QueueLess Clinic");
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        heading.setForeground(MAROON);
        heading.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel instruction = new JLabel("Please select how you want to continue");
        instruction.setAlignmentX(Component.CENTER_ALIGNMENT);
        instruction.setForeground(new Color(95, 95, 100));
        instruction.setFont(new Font("SansSerif", Font.PLAIN, 14));

        center.add(Box.createVerticalGlue());
        center.add(heading);
        center.add(Box.createVerticalStrut(8));
        center.add(instruction);
        center.add(Box.createVerticalStrut(28));

        JPanel choices = new JPanel(new GridLayout(1, 2, 18, 0));
        choices.setOpaque(false);
        choices.setMaximumSize(new Dimension(560, 150));
        choices.add(menuChoice("PATIENT", "Register and check your queue status", () -> { refreshPatientOccupancy(); pageLayout.show(pagePanel, "patient"); }));
        choices.add(menuChoice("STAFF", "Manage the patient queue and consultations", () -> pageLayout.show(pagePanel, "staff")));
        center.add(choices);
        center.add(Box.createVerticalGlue());
        page.add(center, BorderLayout.CENTER);
        return page;
    }

    private JButton menuChoice(String title, String description, Runnable action) {
        JButton button = new JButton("<html><div style='text-align:center;padding:12px;'>"
                + "<span style='font-size:20pt;font-weight:bold;'>" + title + "</span><br><br>"
                + "<span style='font-size:10pt;'>" + description + "</span></div></html>");
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBackground(Color.WHITE);
        button.setForeground(MAROON);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MAROON, 2),
                new EmptyBorder(16, 14, 16, 14)));
        button.addActionListener(e -> action.run());
        return button;
    }

    private JPanel buildPatientMenu() {
        JPanel page = pageContainer();
        JLabel heading = new JLabel("Patient Menu");
        heading.setForeground(MAROON);
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(heading);
        top.add(Box.createVerticalStrut(14));
        patientOccupancyCard = new JPanel(new BorderLayout(0, 7));
        patientOccupancyCard.setBackground(Color.WHITE);
        patientOccupancyCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MID_GRAY), new EmptyBorder(13, 16, 13, 16)));
        JLabel occupancyHeading = new JLabel("CURRENT WAITING ROOM OCCUPANCY");
        occupancyHeading.setForeground(new Color(110, 110, 115));
        occupancyHeading.setFont(new Font("SansSerif", Font.BOLD, 10));
        patientOccupancyValue = new JLabel("0 / 10");
        patientOccupancyValue.setForeground(MAROON);
        patientOccupancyValue.setFont(new Font("SansSerif", Font.BOLD, 25));
        patientOccupancyCard.add(occupancyHeading, BorderLayout.NORTH);
        patientOccupancyCard.add(patientOccupancyValue, BorderLayout.CENTER);
        patientOccupancyCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(patientOccupancyCard);
        page.add(top, BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 12));
        actions.setOpaque(false);
        actions.setMaximumSize(new Dimension(420, 260));
        actions.add(actionButton("Register Patient / Join Queue", this::registerPatient, true));
        actions.add(actionButton("Check Queue Position / Status", this::checkPatientStatus, false));
        actions.add(actionButton("Back to Main Menu", () -> pageLayout.show(pagePanel, "home"), false));

        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.add(actions);
        page.add(wrap, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildStaffMenu() {
        JPanel page = pageContainer();
        JLabel heading = new JLabel("Staff Dashboard");
        heading.setForeground(MAROON);
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        page.add(heading, BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(1, 3, 12, 0));
        stats.setOpaque(false);
        stats.add(statCard("TOTAL REGISTERED", totalValue));
        stats.add(statCard("WAITING PATIENTS", waitingValue));
        waitingRoomCard = waitingRoomCard();
        stats.add(waitingRoomCard);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(stats, BorderLayout.NORTH);
        JLabel queueTitle = new JLabel("Active Patient Queue");
        queueTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        queueTitle.setForeground(MAROON);

        table.setRowHeight(30);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.getTableHeader().setBackground(MAROON);
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(239, 220, 225));
        table.setGridColor(MID_GRAY);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());

        JPanel tablePanel = new JPanel(new BorderLayout(0, 8));
        tablePanel.setOpaque(false);
        tablePanel.add(queueTitle, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(MID_GRAY));
        tablePanel.add(scroll, BorderLayout.CENTER);
        center.add(tablePanel, BorderLayout.CENTER);

        JPanel activePanel = new JPanel(new BorderLayout(8, 0));
        activePanel.setBackground(Color.WHITE);
        activePanel.setBorder(new EmptyBorder(9, 12, 9, 12));
        JLabel activeLabel = new JLabel("CURRENT PATIENT");
        activeLabel.setForeground(MAROON);
        activeLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        activePanel.add(activeLabel, BorderLayout.WEST);
        activeValue.setFont(new Font("SansSerif", Font.PLAIN, 13));
        activePanel.add(activeValue, BorderLayout.CENTER);
        center.add(activePanel, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(190, 10));
        actions.add(actionButton("Refresh Queue", this::refreshDashboard, false));
        actions.add(actionButton("Call Next Patient", this::callNext, true));
        actions.add(actionButton("Update Consultation", this::advanceConsultation, false));
        actions.add(actionButton("Cancel Selected", this::cancelSelected, false));
        actions.add(actionButton("Mark Selected No-Show", this::noShowSelected, false));
        actions.add(actionButton("View Patient History", this::showPatientHistory, false));
        actions.add(actionButton("Session Summary", this::showSessionSummary, false));
        actions.add(actionButton("Back to Main Menu", () -> pageLayout.show(pagePanel, "home"), false));
        page.add(actions, BorderLayout.EAST);
        return page;
    }

    private JPanel waitingRoomCard() {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MID_GRAY),
                new EmptyBorder(13, 16, 13, 16)));
        JLabel heading = new JLabel("WAITING ROOM");
        heading.setForeground(new Color(110, 110, 115));
        heading.setFont(new Font("SansSerif", Font.BOLD, 10));
        capacityValue.setForeground(MAROON);
        capacityValue.setFont(new Font("SansSerif", Font.BOLD, 25));
        card.add(heading, BorderLayout.NORTH);
        card.add(capacityValue, BorderLayout.CENTER);
        return card;
    }

    private JPanel statCard(String label, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MID_GRAY),
                new EmptyBorder(13, 16, 13, 16)));
        JLabel heading = new JLabel(label);
        heading.setForeground(new Color(110, 110, 115));
        heading.setFont(new Font("SansSerif", Font.BOLD, 10));
        value.setForeground(MAROON);
        value.setFont(new Font("SansSerif", Font.BOLD, 25));
        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JButton actionButton(String text, Runnable action, boolean primary) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(12, 10, 12, 10));
        if (primary) {
            button.setBackground(MAROON);
            button.setForeground(Color.WHITE);
        } else {
            button.setBackground(Color.WHITE);
            button.setForeground(MAROON);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(MID_GRAY),
                    new EmptyBorder(11, 9, 11, 9)));
        }
        button.addActionListener(e -> action.run());
        return button;
    }

    private void refreshPatientOccupancy() {
        if (patientOccupancyValue == null || patientOccupancyCard == null) return;
        int waiting = queueManager.waitingCount();
        int capacity = queueManager.getMaxQueueSize();
        boolean alert = waiting > 5;
        patientOccupancyValue.setText((alert ? "!  " : "") + waiting + " / " + capacity);
        patientOccupancyValue.setForeground(MAROON);
        patientOccupancyCard.setBackground(alert ? new Color(250, 235, 239) : Color.WHITE);
        patientOccupancyCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(alert ? MAROON : MID_GRAY, alert ? 2 : 1),
                new EmptyBorder(alert ? 12 : 13, alert ? 15 : 16, alert ? 12 : 13, alert ? 15 : 16)));
        patientOccupancyCard.revalidate();
        patientOccupancyCard.repaint();
    }

    private void registerPatient() {
        if (!queueManager.checkAvailability()) {
            showMessage("The waiting queue is full (10 patients).", "Queue Full", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField nameField = new JTextField();
        JComboBox<String> priority = new JComboBox<>(new String[]{"No", "Yes"});
        JComboBox<String> category = new JComboBox<>(new String[]{"PWD", "Senior Citizen", "Pregnant", "Others"});
        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Patient name"));
        form.add(nameField);
        form.add(new JLabel("Priority patient?"));
        form.add(priority);
        form.add(new JLabel("Priority category (if Yes)"));
        form.add(category);
        int result = JOptionPane.showConfirmDialog(this, form, "Register Patient",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            showMessage("Please enter the patient's name.", "Missing Information", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean isPriority = "Yes".equals(priority.getSelectedItem());
        String patientId = (isPriority ? "PP-" : "RP-") + String.format("%03d", ++patientCount);
        try {
            Patient patient = new Patient(name, patientId);
            QueueTicket ticket;
            if (isPriority) {
                String reason = (String) category.getSelectedItem();
                if ("Others".equals(reason)) {
                    reason = JOptionPane.showInputDialog(this, "Please specify the priority reason:", "Other Priority Category",
                            JOptionPane.QUESTION_MESSAGE);
                    if (reason == null || reason.trim().isEmpty()) {
                        patientCount--;
                        return;
                    }
                }
                PriorityRequest request = new PriorityRequest("PR-" + patientCount, patient, reason);
                nurse.approvePriority(request);
                ticket = queueManager.manageQueue(patient, request);
            } else {
                ticket = patient.requestQueue(queueManager);
            }
            monitor.patientArrived();
            saveData();
            refreshDashboard();
            notice.setText("Registered " + name + " • " + patientId + " • " + ticket.getTypeLabel()
                    + " ticket #" + ticket.getTicketNumber() + " • Queue position " + ticket.getPosition(queueManager));
        } catch (RuntimeException ex) {
            patientCount--;
            showMessage("Registration failed: " + ex.getMessage(), "Registration Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void callNext() {
        try {
            if (queueManager.waitingCount() == 0) {
                showMessage("There are no patients waiting.", "Queue", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            QueueTicket ticket = nurse.callPatient(queueManager);
            if (ticket == null) {
                showMessage("Finish the current consultation first.", "Active Consultation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            monitor.patientLeft();
            saveData();
            refreshDashboard();
            notice.setText("Now calling " + ticket.getPatient().getName() + " (" + ticket.getPatient().getPatientID() + ").");
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage(), "Unable to Call Patient", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void advanceConsultation() {
        QueueTicket active = queueManager.findActive();
        if (active == null) {
            showMessage("There is no active patient.", "Consultation", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            String status = doctor.advanceConsultation(queueManager, active);
            saveData();
            refreshDashboard();
            notice.setText("Patient " + active.getPatient().getName() + " status updated to " + status + ".");
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage(), "Consultation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private QueueTicket selectedTicket() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showMessage("Please select a patient from the table first.", "Select Patient", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        String id = String.valueOf(tableModel.getValueAt(table.convertRowIndexToModel(row), 1));
        return queueManager.findByPatientID(id);
    }

    private void cancelSelected() {
        QueueTicket ticket = selectedTicket();
        if (ticket == null) return;
        if (queueManager.markCancelled(ticket)) {
            monitor.patientLeft();
            saveData();
            refreshDashboard();
            notice.setText(ticket.getPatient().getPatientID() + " was cancelled.");
        } else showMessage("Only waiting patients can be cancelled.", "Cannot Cancel", JOptionPane.WARNING_MESSAGE);
    }

    private void noShowSelected() {
        QueueTicket ticket = selectedTicket();
        if (ticket == null) return;
        if (nurse.markNoShow(queueManager, ticket)) {
            monitor.patientLeft();
            saveData();
            refreshDashboard();
            notice.setText(ticket.getPatient().getPatientID() + " was marked as no-show.");
        } else showMessage("Only waiting patients can be marked as no-show.", "Cannot Mark No-Show", JOptionPane.WARNING_MESSAGE);
    }

    private void checkPatientStatus() {
        String id = JOptionPane.showInputDialog(this, "Enter Patient ID (e.g. RP-001 or PP-002):",
                "Check Patient Status", JOptionPane.QUESTION_MESSAGE);
        if (id == null || id.trim().isEmpty()) return;
        QueueTicket ticket = queueManager.findByPatientID(id.trim());
        if (ticket == null) {
            showMessage("No patient found with ID " + id.trim(), "Not Found", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String details = ticket.getPatient().getName() + "\nPatient ID: " + ticket.getPatient().getPatientID()
                + "\nType: " + ticket.getTypeLabel() + "\nStatus: " + ticket.getStatus();
        if ("Waiting".equals(ticket.getStatus())) details += "\nQueue position: " + ticket.getPosition(queueManager);
        showMessage(details, "Patient Status", JOptionPane.INFORMATION_MESSAGE);
    }

    private int dashboardStatusOrder(String status) {
        if ("Called".equals(status)) return 0;
        if ("In Consultation".equals(status)) return 1;
        if ("Waiting".equals(status)) return 2;
        return 3;
    }

    private void refreshDashboard() {
        tableModel.setRowCount(0);
        // Keep Priority Patients (PP) before Regular Patients (RP).
        // Within each patient type, show called/in-consultation patients before those still waiting.
        // The display order is independent of queue position and never changes queue behavior.
        List<QueueTicket> activeTickets = new java.util.ArrayList<>();
        for (QueueTicket ticket : queueManager.getAllTickets()) {
            // Keep terminal records in the ledger/history, but off the active dashboard.
            if (!isTerminalStatus(ticket.getStatus())) activeTickets.add(ticket);
        }
        activeTickets.sort((a, b) -> {
            int priorityOrder = Boolean.compare(b.isPriority(), a.isPriority());
            if (priorityOrder != 0) return priorityOrder;

            int aStatusOrder = dashboardStatusOrder(a.getStatus());
            int bStatusOrder = dashboardStatusOrder(b.getStatus());
            if (aStatusOrder != bStatusOrder) return Integer.compare(aStatusOrder, bStatusOrder);

            int aPosition = queueManager.positionOf(a);
            int bPosition = queueManager.positionOf(b);
            if (aPosition > 0 && bPosition > 0) return Integer.compare(aPosition, bPosition);
            return Integer.compare(a.getTicketNumber(), b.getTicketNumber());
        });
        for (QueueTicket ticket : activeTickets) {
            int position = queueManager.positionOf(ticket);
            tableModel.addRow(new Object[]{
                    ticket.getTicketNumber(),
                    ticket.getPatient().getPatientID(),
                    ticket.getPatient().getName(),
                    ticket.getTypeLabel(),
                    ticket.getStatus(),
                    position == 0 ? "—" : position
            });
        }
        totalValue.setText(String.valueOf(queueManager.totalRegistered()));
        waitingValue.setText(String.valueOf(queueManager.waitingCount()));
        boolean occupancyAlert = monitor.monitorOccupancy();
        String occupancy = queueManager.waitingCount() + " / " + queueManager.getMaxQueueSize();
        capacityValue.setText(occupancyAlert ? "!  " + occupancy : occupancy);
        capacityValue.setForeground(MAROON);
        refreshPatientOccupancy();
        if (waitingRoomCard != null) {
            waitingRoomCard.setBackground(occupancyAlert ? new Color(250, 235, 239) : Color.WHITE);
            waitingRoomCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(occupancyAlert ? MAROON : MID_GRAY,
                            occupancyAlert ? 2 : 1),
                    new EmptyBorder(13, 16, 13, 16)));
        }
        QueueTicket active = queueManager.findActive();
        activeValue.setText(active == null ? "No active patient"
                : active.getPatient().getName() + " • " + active.getStatus());
        if (occupancyAlert) notice.setText("!  Alert: waiting room occupancy is above the threshold.");
        else notice.setText("Waiting room occupancy is within the normal range.");
    }


    private boolean isTerminalStatus(String status) {
        return "Completed".equals(status) || "Cancelled".equals(status) || "No-show".equals(status);
    }

    private void showPatientHistory() {
        String[] columns = {"Queue #", "Patient ID", "Patient Name", "Type", "Final Status"};
        DefaultTableModel historyModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (QueueTicket ticket : queueManager.getAllTickets()) {
            if (!isTerminalStatus(ticket.getStatus())) continue;
            historyModel.addRow(new Object[]{ticket.getTicketNumber(),
                    ticket.getPatient().getPatientID(), ticket.getPatient().getName(),
                    ticket.getTypeLabel(), ticket.getStatus()});
        }
        JTable historyTable = new JTable(historyModel);
        historyTable.setRowHeight(28);
        historyTable.setFillsViewportHeight(true);
        historyTable.getTableHeader().setBackground(MAROON);
        historyTable.getTableHeader().setForeground(Color.WHITE);
        historyTable.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());
        JScrollPane scroll = new JScrollPane(historyTable);
        scroll.setPreferredSize(new Dimension(680, 330));
        if (historyModel.getRowCount() == 0) {
            showMessage("There are no completed, cancelled, or no-show records yet.",
                    "Patient History", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, scroll, "Patient History", JOptionPane.PLAIN_MESSAGE);
        }
    }

    private void showSessionSummary() {
        SessionReport report = new SessionReport("SR-" + java.time.LocalDate.now(), queueManager, monitor);
        String[] columns = {"Session Metric", "Total / Value"};
        Object[][] rows = {
                {"Total Registered Patients", queueManager.totalRegistered()},
                {"Completed Consultations", queueManager.countByStatus("Completed")},
                {"Cancellations", queueManager.countByStatus("Cancelled")},
                {"No-shows", queueManager.countByStatus("No-show")},
                {"Waiting-room Occupancy", monitor.getCurrentOccupancy() + " / " + queueManager.getMaxQueueSize()}
        };
        DefaultTableModel summaryModel = new DefaultTableModel(rows, columns) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable summaryTable = new JTable(summaryModel) {
            @Override public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer,
                    int row, int column) {
                Component component = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    Color background;
                    switch (row) {
                        case 1: background = new Color(214, 242, 220); break; // Completed: green
                        case 2: background = new Color(232, 232, 235); break; // Cancelled: gray
                        case 3: background = new Color(255, 220, 220); break; // No-show: red
                        case 4: background = monitor.monitorOccupancy()
                                ? new Color(255, 244, 190) : new Color(213, 232, 255); // Occupancy
                        default: background = new Color(239, 220, 225); // Registered: light maroon
                    }
                    component.setBackground(background);
                    component.setForeground(new Color(55, 35, 40));
                }
                return component;
            }
        };
        summaryTable.setRowHeight(34);
        summaryTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        summaryTable.setFillsViewportHeight(true);
        summaryTable.setGridColor(new Color(225, 215, 218));
        summaryTable.setSelectionBackground(new Color(220, 195, 202));
        summaryTable.getTableHeader().setBackground(MAROON);
        summaryTable.getTableHeader().setForeground(Color.WHITE);
        summaryTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        summaryTable.getColumnModel().getColumn(0).setPreferredWidth(230);
        summaryTable.getColumnModel().getColumn(1).setPreferredWidth(130);

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));
        JLabel heading = new JLabel("Session Report " + report.getReportID() + "   •   " + report.getDate());
        heading.setFont(new Font("SansSerif", Font.BOLD, 14));
        heading.setForeground(MAROON);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(new JScrollPane(summaryTable), BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(470, 270));
        JOptionPane.showMessageDialog(this, panel, "Session Summary", JOptionPane.PLAIN_MESSAGE);
    }

    private static class StatusCellRenderer extends DefaultTableCellRenderer {
        private static final Color WAITING_BG = new Color(255, 244, 190);
        private static final Color CONSULT_BG = new Color(213, 232, 255);
        private static final Color COMPLETED_BG = new Color(214, 242, 220);
        private static final Color NOSHOW_BG = new Color(255, 220, 220);
        private static final Color CANCELLED_BG = new Color(232, 232, 235);
        private static final Color CALLED_BG = new Color(239, 222, 250);

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            String status = value == null ? "" : value.toString();
            Color background;
            Color foreground = new Color(55, 55, 60);
            switch (status) {
                case "Waiting": background = WAITING_BG; break;
                case "In Consultation": background = CONSULT_BG; break;
                case "Completed": background = COMPLETED_BG; break;
                case "No-show": background = NOSHOW_BG; break;
                case "Cancelled": background = CANCELLED_BG; break;
                case "Called": background = CALLED_BG; break;
                default: background = Color.WHITE;
            }
            if (selected) {
                c.setBackground(new Color(239, 220, 225));
                c.setForeground(MAROON);
            } else {
                c.setBackground(background);
                c.setForeground(foreground);
            }
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(getFont().deriveFont(Font.BOLD));
            return c;
        }
    }

    private void loadData() {
        try {
            patientCount = dataStore.loadInto(queueManager);
            monitor.restoreOccupancy(queueManager.waitingCount());
        } catch (IOException | RuntimeException ex) {
            JOptionPane.showMessageDialog(null, "Saved data could not be loaded:\n" + ex.getMessage(),
                    "Data Loading Warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void saveData() {
        try {
            dataStore.save(queueManager);
        } catch (IOException ex) {
            notice.setText("Warning: records could not be saved: " + ex.getMessage());
        }
    }

    private void exitApp() {
        saveData();
        dispose();
        System.exit(0);
    }

    private void showMessage(String message, String title, int type) {
        JOptionPane.showMessageDialog(this, message, title, type);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClinicGUI().setVisible(true));
    }
}
