import java.util.Scanner;

// Console menu only: it asks for input, calls the other classes, and holds no clinic rules.
public class ClinicSystem {
    private final Scanner in = new Scanner(System.in);
    private final QueueManager queueManager = new QueueManager();
    private final WaitingRoomMonitor monitor = new WaitingRoomMonitor(5);
    private final ClinicStaff nurse = new Nurse("S-001", "Ana");
    private final ClinicStaff doctor = new Doctor("S-002", "Dr. Ben");
    private final InputValidator validator = new InputValidator();
    private final SessionReport report = new SessionReport("R-001", queueManager, monitor);
    private int patientCount = 0;

    // Main menu lets the user choose which role/menu to use.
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
            String choice = in.hasNextLine() ? in.nextLine() : "0";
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
        boolean inPatientMenu = true;
        while (inPatientMenu) {
            System.out.println("\n===== PATIENT MENU =====");
            System.out.println("1. Register Patient / Join Queue");
            System.out.println("2. Check Queue Position / Status");
            System.out.println("3. Request Priority Handling (during registration)");
            System.out.println("0. Back to Main Menu");
            System.out.print("Choose: ");
            String choice = in.hasNextLine() ? in.nextLine() : "0";
            if (!validator.validateMenuChoice(choice, 0, 3)) {
                validator.showErrorMessage("enter a number from 0 to 3.");
                continue;
            }
            switch (Integer.parseInt(choice.trim())) {
                case 1 -> registerPatient(false);
                case 2 -> checkStatus();
                case 3 -> registerPatient(true);
                case 0 -> inPatientMenu = false;
            }
        }
    }

    private void staffMenu() {
        boolean inStaffMenu = true;
        while (inStaffMenu) {
            System.out.println("\n===== CLINIC STAFF MENU =====");
            System.out.println("1. Manage Patient Arrivals / Call Next Patient");
            System.out.println("2. Update Consultation Progress");
            System.out.println("3. Cancel a Waiting Patient");
            System.out.println("4. Mark a Waiting Patient as No-Show");
            System.out.println("5. Monitor Waiting-Room Occupancy");
            System.out.println("6. View Session Summary");
            System.out.println("0. Back to Main Menu");
            System.out.print("Choose: ");
            String choice = in.hasNextLine() ? in.nextLine() : "0";
            if (!validator.validateMenuChoice(choice, 0, 6)) {
                validator.showErrorMessage("enter a number from 0 to 6.");
                continue;
            }
            switch (Integer.parseInt(choice.trim())) {
                case 1 -> callNext();
                case 2 -> updateConsultation();
                case 3 -> cancelPatient();
                case 4 -> markNoShow();
                case 5 -> checkWaitingRoom();
                case 6 -> report.displayReport();
                case 0 -> inStaffMenu = false;
            }
        }
    }

    // The regular registration flow does not ask for priority; the priority option does.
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
        Patient patient = new Patient(name.trim(), String.format("P-%03d", ++patientCount));
        QueueTicket ticket;
        if (priorityRequested) {
            String reason = ask("Priority reason: ");
            if (!validator.validateInput(reason)) {
                validator.showErrorMessage("priority reason cannot be empty.");
                patientCount--;
                return;
            }
            PriorityRequest request = new PriorityRequest("PR-" + patientCount, patient, reason.trim());
            nurse.approvePriority(request);
            ticket = queueManager.manageQueue(patient, request);
            System.out.println("Priority request " + request.getStatus() + ".");
        } else {
            ticket = patient.requestQueue(queueManager);
        }
        monitor.patientArrived();
        System.out.println(patient.getName() + " (" + patient.getPatientID() + ") got " + ticket.getTypeLabel() + " ticket #"
                + ticket.getTicketNumber() + ", position " + ticket.getPosition(queueManager));
        if (monitor.monitorOccupancy()) monitor.alertStaff();
    }

    private void checkStatus() {
        QueueTicket ticket = askTicket();
        if (ticket == null) return;
        String text = ticket.getTypeLabel() + " ticket #" + ticket.getTicketNumber() + ": " + ticket.getStatus();
        if (ticket.getStatus().equals("Waiting")) text += ", position " + ticket.getPosition(queueManager);
        System.out.println(text);
    }

    private void callNext() {
        if (queueManager.waitingCount() == 0) {
            System.out.println("No patients are waiting.");
            return;
        }
        QueueTicket ticket = nurse.callPatient(queueManager);
        if (ticket == null) {
            System.out.println("Finish the current consultation first.");
            return;
        }
        monitor.patientLeft();
        System.out.println(nurse.getRole() + " " + nurse.getName() + " calling " + ticket.getTypeLabel() + " ticket #" + ticket.getTicketNumber()
                + " (" + ticket.getPatient().getName() + ")");
    }

    private void updateConsultation() {
        QueueTicket ticket = queueManager.findActive();
        if (ticket == null) {
            System.out.println("No patient is currently called or in consultation.");
            return;
        }
        String status = doctor.advanceConsultation(queueManager, ticket);
        System.out.println(doctor.getRole() + " " + doctor.getName() + ": ticket #"
                + ticket.getTicketNumber() + " is now: " + status);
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

    private String ask(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine() : "";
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
