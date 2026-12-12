import java.util.Scanner;

// Console boundary: gathers input, delegates business rules, and renders results.
public class ClinicSystem {
    private final Scanner in;
    private final QueueManager queueManager;
    private final WaitingRoomMonitor monitor;
    private final ClinicStaff nurse;
    private final ClinicStaff doctor;
    private final InputValidator validator;
    private final SessionReport report;
    private int patientCount = 0;

    public ClinicSystem() {
        this(new Scanner(System.in), new QueueManager(), new WaitingRoomMonitor(5),
             new Nurse("S-001", "Ana"), new Doctor("S-002", "Dr. Ben"));
    }

    // Dependency-injection constructor makes the console flow straightforward to test.
    ClinicSystem(Scanner in, QueueManager queueManager, WaitingRoomMonitor monitor,
                 ClinicStaff nurse, ClinicStaff doctor) {
        if (in == null || queueManager == null || monitor == null || nurse == null || doctor == null)
            throw new IllegalArgumentException("Clinic dependencies are required.");
        this.in = in;
        this.queueManager = queueManager;
        this.monitor = monitor;
        this.nurse = nurse;
        this.doctor = doctor;
        this.validator = new InputValidator();
        this.report = new SessionReport("R-001", queueManager, monitor);
    }

    public void displayMenu() {
        System.out.println("\n===== QueueLess Clinic System =====");
        System.out.println("1. Patient Menu");
        System.out.println("2. Clinic Staff Menu");
        System.out.println("0. Exit");
        System.out.print("Choose: ");
    }

    public void run() {
        boolean running = true;
        while (running) {
            displayMenu();
            String choice = readLine();
            if (!validator.validateMenuChoice(choice, 0, 2)) {
                validator.showErrorMessage("enter 0, 1, or 2.");
                continue;
            }
            switch (Integer.parseInt(choice.trim())) {
                case 1 -> patientMenu();
                case 2 -> staffMenu();
                case 0 -> running = false;
            }
        }
        System.out.println("Goodbye.");
    }

    private void patientMenu() {
        boolean active = true;
        while (active) {
            System.out.println("\n===== PATIENT MENU =====");
            System.out.println("1. Register Patient / Join Queue");
            System.out.println("2. Check Queue Position / Status");
            System.out.println("3. Request Priority Handling (during registration)");
            System.out.println("0. Back to Main Menu");
            System.out.print("Choose: ");
            String choice = readLine();
            if (!validator.validateMenuChoice(choice, 0, 3)) {
                validator.showErrorMessage("enter a number from 0 to 3.");
                continue;
            }
            switch (Integer.parseInt(choice.trim())) {
                case 1 -> registerPatient(false);
                case 2 -> checkStatus();
                case 3 -> registerPatient(true);
                case 0 -> active = false;
            }
        }
    }

    // Staff view exposes queue operations, active consultation, occupancy, and session report.
    private void staffMenu() {
        boolean active = true;
        while (active) {
            System.out.println("\n===== CLINIC STAFF MENU =====");
            System.out.println("1. Call Next Patient");
            System.out.println("2. Update Consultation Progress");
            System.out.println("3. Cancel a Waiting Patient");
            System.out.println("4. Mark a Waiting Patient as No-Show");
            System.out.println("5. Monitor Waiting-Room Occupancy");
            System.out.println("6. View Session Summary");
            System.out.println("7. View Waiting Queue");
            System.out.println("8. View Active Patient");
            System.out.println("0. Back to Main Menu");
            System.out.print("Choose: ");
            String choice = readLine();
            if (!validator.validateMenuChoice(choice, 0, 8)) {
                validator.showErrorMessage("enter a number from 0 to 8.");
                continue;
            }
            switch (Integer.parseInt(choice.trim())) {
                case 1 -> callNext();
                case 2 -> updateConsultation();
                case 3 -> cancelPatient();
                case 4 -> markNoShow();
                case 5 -> checkWaitingRoom();
                case 6 -> report.displayReport();
                case 7 -> displayWaitingQueue();
                case 8 -> displayActivePatient();
                case 0 -> active = false;
            }
        }
    }

    private void registerPatient(boolean priorityRequested) {
        if (!queueManager.checkAvailability()) {
            System.out.println("The queue is full. Please try again later.");
            return;
        }
        String name = ask("Patient name: ");
        if (!validator.validateInput(name)) {
            validator.showErrorMessage("name cannot be empty.");
            return;
        }

        Patient patient = null;
        try {
            patient = new Patient(name.trim(), String.format("P-%03d", patientCount + 1));
            QueueTicket ticket;
            if (priorityRequested) {
                String reason = ask("Priority reason: ");
                if (!validator.validateInput(reason)) {
                    validator.showErrorMessage("priority reason cannot be empty.");
                    return;
                }
                PriorityRequest request = new PriorityRequest("PR-" + (patientCount + 1), patient, reason.trim());
                nurse.approvePriority(request);
                ticket = queueManager.manageQueue(patient, request);
                System.out.println("Priority request " + request.getStatus() + ".");
            } else {
                ticket = patient.requestQueue(queueManager);
            }
            patientCount++;
            monitor.patientArrived();
            System.out.println(patient.getName() + " (" + patient.getPatientID() + ") got "
                    + ticket.getTypeLabel() + " ticket #" + ticket.getTicketNumber()
                    + ", position " + ticket.getPosition(queueManager));
            if (monitor.monitorOccupancy()) monitor.alertStaff();
        } catch (QueueFullException ex) {
            System.out.println("Registration failed: " + ex.getMessage());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Registration failed: " + ex.getMessage());
        }
    }

    private void checkStatus() {
        QueueTicket ticket = askTicket();
        if (ticket == null) return;
        String text = ticket.getTypeLabel() + " ticket #" + ticket.getTicketNumber() + ": " + ticket.getStatus();
        if ("Waiting".equals(ticket.getStatus())) text += ", position " + ticket.getPosition(queueManager);
        System.out.println(text);
    }

    private void callNext() {
        if (queueManager.waitingCount() == 0) {
            System.out.println("No patients are waiting.");
            return;
        }
        try {
            QueueTicket ticket = nurse.callPatient(queueManager);
            if (ticket == null) {
                System.out.println("Finish the current consultation first.");
                return;
            }
            monitor.patientLeft();
            System.out.println(nurse.getRole() + " " + nurse.getName() + " calling "
                    + ticket.getTypeLabel() + " ticket #" + ticket.getTicketNumber()
                    + " (" + ticket.getPatient().getName() + ")");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Unable to call next patient: " + ex.getMessage());
        }
    }

    private void updateConsultation() {
        QueueTicket ticket = queueManager.findActive();
        if (ticket == null) {
            System.out.println("No patient is currently called or in consultation.");
            return;
        }
        try {
            String status = doctor.advanceConsultation(queueManager, ticket);
            if (status == null) {
                System.out.println("The consultation cannot be advanced by this staff member.");
            } else {
                System.out.println(doctor.getRole() + " " + doctor.getName()
                        + ": ticket #" + ticket.getTicketNumber() + " is now: " + status);
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Unable to update consultation: " + ex.getMessage());
        }
    }

    private void cancelPatient() {
        QueueTicket ticket = askTicket();
        if (ticket == null) return;
        if (queueManager.markCancelled(ticket)) {
            monitor.patientLeft();
            System.out.println("Ticket #" + ticket.getTicketNumber() + " cancelled.");
        } else {
            System.out.println("Only waiting patients can be cancelled.");
        }
    }

    private void markNoShow() {
        QueueTicket ticket = askTicket();
        if (ticket == null) return;
        if (nurse.markNoShow(queueManager, ticket)) {
            monitor.patientLeft();
            System.out.println("Ticket #" + ticket.getTicketNumber() + " marked as no-show.");
        } else {
            System.out.println("Only waiting patients can be marked as no-show.");
        }
    }

    private void checkWaitingRoom() {
        System.out.println("Waiting room: " + monitor.getCurrentOccupancy() + "/" + monitor.getCapacity());
        if (monitor.monitorOccupancy()) monitor.alertStaff();
        else System.out.println("Occupancy is within capacity.");
    }

    private void displayWaitingQueue() {
        if (queueManager.getQueueList().isEmpty()) {
            System.out.println("The waiting queue is empty.");
            return;
        }
        System.out.println("\n--- Waiting Queue (front to back) ---");
        int position = 1;
        for (QueueTicket ticket : queueManager.getQueueList()) {
            System.out.println(position++ + ". " + ticket.getPatient().getPatientID() + " - "
                    + ticket.getPatient().getName() + " | " + ticket.getTypeLabel()
                    + " ticket #" + ticket.getTicketNumber() + " | " + ticket.getStatus());
        }
    }

    private void displayActivePatient() {
        QueueTicket ticket = queueManager.findActive();
        if (ticket == null) {
            System.out.println("There is no active patient.");
            return;
        }
        System.out.println("Active patient: " + ticket.getPatient().getPatientID() + " - "
                + ticket.getPatient().getName() + " | ticket #" + ticket.getTicketNumber()
                + " | " + ticket.getStatus());
    }

    private String ask(String prompt) {
        System.out.print(prompt);
        return readLine();
    }

    private String readLine() {
        return in.hasNextLine() ? in.nextLine() : "0";
    }

    private QueueTicket askTicket() {
        String id = ask("Patient ID (e.g. P-001): ");
        if (!validator.validateInput(id)) {
            validator.showErrorMessage("patient ID cannot be empty.");
            return null;
        }
        QueueTicket ticket = queueManager.findByPatientID(id.trim());
        if (ticket == null) System.out.println("No patient found with ID " + id.trim() + ".");
        return ticket;
    }
}
