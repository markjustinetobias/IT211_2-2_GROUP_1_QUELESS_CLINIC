import java.util.ArrayList;
import java.util.List;

/**
 * Simple automated tests for the concrete subclasses in QueueLess Clinic.
 * Run with: javac *.java && java TestEachType
 */
public class TestEachType {
    private static int passed = 0;

    public static void main(String[] args) {
        testPersonSubclassesShareGetters();
        testEveryClinicStaffType();
        testEveryQueueTicketType();
        testPatientQueueOperation();
        testStaffQueueOperationAcrossTypes();

        System.out.println("\nTest results: " + passed + " tests passed.");
        System.out.println("All type tests passed.");
    }

    private static void testPersonSubclassesShareGetters() {
        Person[] people = {
            new Patient("  Mia Santos  ", " P-101 "),
            new Nurse(" S-101 ", " Ana Cruz "),
            new Doctor(" S-102 ", " Ben Reyes ")
        };
        String[] expectedNames = {"Mia Santos", "Ana Cruz", "Ben Reyes"};
        String[] expectedIds = {"P-101", "S-101", "S-102"};

        for (int i = 0; i < people.length; i++) {
            check(expectedNames[i].equals(people[i].getName()),
                    people[i].getClass().getSimpleName() + " inherits getName()");
            check(expectedIds[i].equals(people[i].getId()),
                    people[i].getClass().getSimpleName() + " inherits getId()");
        }
    }

    private static void testEveryClinicStaffType() {
        ClinicStaff[] staff = {
            new Nurse("S-201", "Nina"),
            new Doctor("S-202", "David")
        };
        String[] expectedRoles = {"Nurse", "Doctor"};
        boolean[] expectedConsultPermission = {false, true};

        for (int i = 0; i < staff.length; i++) {
            check(expectedRoles[i].equals(staff[i].getRole()),
                    staff[i].getClass().getSimpleName() + " returns the correct role");
            check(expectedConsultPermission[i] == staff[i].canConsult(),
                    staff[i].getClass().getSimpleName() + " returns the correct consultation permission");
        }
    }

    private static void testEveryQueueTicketType() {
        Patient regularPatient = new Patient("Regular Patient", "P-301");
        Patient priorityPatient = new Patient("Priority Patient", "P-302");
        QueueTicket regular = new RegularTicket(regularPatient);
        QueueTicket priority = new PriorityTicket(priorityPatient);

        QueueTicket[] tickets = {regular, priority};
        String[] expectedLabels = {"Regular", "Priority"};
        boolean[] expectedPriority = {false, true};

        for (int i = 0; i < tickets.length; i++) {
            check(expectedLabels[i].equals(tickets[i].getTypeLabel()),
                    tickets[i].getClass().getSimpleName() + " returns the correct label");
            check(expectedPriority[i] == tickets[i].isPriority(),
                    tickets[i].getClass().getSimpleName() + " returns the correct priority value");
            check("Waiting".equals(tickets[i].getStatus()),
                    tickets[i].getClass().getSimpleName() + " starts in Waiting status");
            tickets[i].updateStatus("Called");
            check("In Consultation".equals(tickets[i].nextConsultationStatus()),
                    tickets[i].getClass().getSimpleName() + " uses the shared next-status operation");
        }

        List<QueueTicket> line = new ArrayList<>();
        line.add(new PriorityTicket(new Patient("Existing Priority", "P-303")));
        line.add(new RegularTicket(new Patient("Existing Regular", "P-304")));
        check(priority.insertPosition(line) == 1, "PriorityTicket inserts after existing priority tickets");
        check(regular.insertPosition(line) == 2, "RegularTicket inserts at the end of the line");
    }

    private static void testPatientQueueOperation() {
        QueueManager manager = new QueueManager();
        Patient patient = new Patient("Lara", "P-401");
        QueueTicket ticket = patient.requestQueue(manager);
        check(ticket == patient.getTicket(), "Patient requestQueue() assigns the created ticket");
        check("Waiting".equals(patient.checkStatus()), "Patient checkStatus() reports Waiting");
        check(manager.findByPatientID("P-401") == ticket, "QueueManager finds the patient's ticket");
    }

    private static void testStaffQueueOperationAcrossTypes() {
        QueueManager nurseManager = new QueueManager();
        Patient first = new Patient("Patient One", "P-501");
        nurseManager.manageQueue(first);
        ClinicStaff nurse = new Nurse("S-501", "Nurse One");
        QueueTicket calledByNurse = nurse.callPatient(nurseManager);
        check(calledByNurse != null && "Called".equals(calledByNurse.getStatus()),
                "Nurse can call the next patient");

        QueueManager doctorManager = new QueueManager();
        Patient second = new Patient("Patient Two", "P-502");
        doctorManager.manageQueue(second);
        ClinicStaff doctor = new Doctor("S-502", "Doctor One");
        QueueTicket calledByDoctor = doctor.callPatient(doctorManager);
        check(calledByDoctor != null && "Called".equals(calledByDoctor.getStatus()),
                "Doctor inherits the same callPatient() operation");
        check("In Consultation".equals(doctor.advanceConsultation(doctorManager, calledByDoctor)),
                "Doctor advances a ticket into consultation");
        check(nurse.advanceConsultation(nurseManager, calledByNurse) == null,
                "Nurse does not advance consultation");
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError("FAILED: " + description);
        }
        passed++;
        System.out.println("PASS: " + description);
    }
}
