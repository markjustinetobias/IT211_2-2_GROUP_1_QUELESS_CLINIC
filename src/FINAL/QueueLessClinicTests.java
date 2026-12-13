import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Lightweight automated rule tests. Run with:
 *   javac *.java && java QueueLessClinicTests
 */
public class QueueLessClinicTests {
    private static int passed = 0;

    public static void main(String[] args) {
        testRegularTicketsJoinBack();
        testPriorityTicketsJoinAheadOfRegular();
        testQueueCapacityIsEnforced();
        testOnlyWaitingTicketsCanBeCancelled();
        testTicketStatusTransitions();
        testOnlyNursesCanApprovePriority();
        testOnlyDoctorsCanAdvanceConsultations();
        testOnlyOnePatientCanBeActive();
        testWaitingQueueIsReadOnlySnapshot();
        testCsvPersistenceRestoresQueueAndStatuses();
        testCsvPersistenceEscapesNames();
        System.out.println("\nAssertions passed: " + passed);
    }

    private static void testRegularTicketsJoinBack() {
        QueueManager q = new QueueManager();
        Patient a = patient("P-101"), b = patient("P-102");
        q.manageQueue(a); q.manageQueue(b);
        check(q.getQueueList().get(0).getPatient() == a && q.getQueueList().get(1).getPatient() == b,
              "regular tickets join the back");
    }

    private static void testPriorityTicketsJoinAheadOfRegular() {
        QueueManager q = new QueueManager();
        Patient regular1 = patient("P-201"), priority1 = patient("P-202");
        Patient regular2 = patient("P-203"), priority2 = patient("P-204");
        q.manageQueue(regular1);
        addApprovedPriority(q, priority1, "PR-202");
        q.manageQueue(regular2);
        addApprovedPriority(q, priority2, "PR-204");
        List<QueueTicket> line = q.getQueueList();
        check(line.get(0).getPatient() == priority1 && line.get(1).getPatient() == priority2
              && line.get(2).getPatient() == regular1 && line.get(3).getPatient() == regular2,
              "priority order is FIFO ahead of regular tickets");
    }

    private static void testQueueCapacityIsEnforced() {
        QueueManager q = new QueueManager(1);
        q.manageQueue(patient("P-301"));
        expect(QueueFullException.class, () -> q.manageQueue(patient("P-302")));
        check(!q.checkAvailability(), "queue reports full at configured capacity");
    }

    private static void testOnlyWaitingTicketsCanBeCancelled() {
        QueueManager q = new QueueManager();
        QueueTicket t = q.manageQueue(patient("P-401"));
        check(q.markCancelled(t), "waiting ticket can be cancelled");
        check(!q.markCancelled(t), "cancelled ticket cannot be cancelled twice");
    }

    private static void testTicketStatusTransitions() {
        QueueManager q = new QueueManager();
        QueueTicket t = q.manageQueue(patient("P-501"));
        q.processNext();
        t.updateStatus("In Consultation");
        t.updateStatus("Completed");
        expect(IllegalArgumentException.class, () -> t.updateStatus("Waiting"));
        check("Completed".equals(t.getStatus()), "invalid transition is rejected");
    }

    private static void testOnlyNursesCanApprovePriority() {
        PriorityRequest request = new PriorityRequest("PR-601", patient("P-601"), "Urgent");
        expect(IllegalArgumentException.class, () -> request.approveRequest(new Doctor("D-1", "Doctor")));
        request.approveRequest(new Nurse("N-1", "Nurse"));
        check("Approved".equals(request.getStatus()), "nurse can approve priority request");
    }

    private static void testOnlyDoctorsCanAdvanceConsultations() {
        QueueManager q = new QueueManager();
        QueueTicket t = q.manageQueue(patient("P-701"));
        q.processNext();
        Nurse nurse = new Nurse("N-2", "Nurse");
        Doctor doctor = new Doctor("D-2", "Doctor");
        check(nurse.advanceConsultation(q, t) == null, "nurse cannot advance consultation");
        check("In Consultation".equals(doctor.advanceConsultation(q, t)), "doctor advances consultation");
    }

    private static void testOnlyOnePatientCanBeActive() {
        QueueManager q = new QueueManager();
        q.manageQueue(patient("P-801"));
        q.manageQueue(patient("P-802"));
        check(q.processNext() != null, "first patient is called");
        check(q.processNext() == null, "second patient waits until active consultation finishes");
    }

    private static void testWaitingQueueIsReadOnlySnapshot() {
        QueueManager q = new QueueManager();
        q.manageQueue(patient("P-901"));
        List<QueueTicket> snapshot = q.getQueueList();
        q.manageQueue(patient("P-902"));
        check(snapshot.size() == 1 && q.getQueueList().size() == 2,
              "queue getter returns an immutable snapshot");
        expect(UnsupportedOperationException.class, () -> snapshot.clear());
    }

    private static void testCsvPersistenceRestoresQueueAndStatuses() {
        Path file = null;
        try {
            file = Files.createTempFile("queueless-clinic-test", ".csv");
            QueueManager original = new QueueManager();
            Patient regular = new Patient("Regular Patient", "P-1101");
            Patient priority = new Patient("Priority Patient", "P-1102");
            QueueTicket regularTicket = original.manageQueue(regular);
            PriorityRequest request = new PriorityRequest("PR-1102", priority, "Urgent");
            request.approveRequest(new Nurse("N-TEST", "Test Nurse"));
            QueueTicket priorityTicket = original.manageQueue(priority, request);
            original.processNext(); // priority patient is called; regular patient remains waiting

            CsvDataStore store = new CsvDataStore(file);
            store.save(original);
            QueueManager restored = new QueueManager();
            int lastPatientNumber = store.loadInto(restored);

            check(lastPatientNumber == 1102, "CSV load restores the latest patient ID counter");
            check(restored.totalRegistered() == 2, "CSV load restores all patient records");
            check(restored.findByPatientID("P-1102") != null
                    && "Called".equals(restored.findByPatientID("P-1102").getStatus()),
                    "CSV load restores active ticket status");
            check(restored.getQueueList().size() == 1
                    && restored.getQueueList().get(0).getPatient().getPatientID().equals("P-1101"),
                    "CSV load restores waiting queue order");
            check(restored.findByPatientID("P-1101").getTicketNumber() == regularTicket.getTicketNumber()
                    && restored.findByPatientID("P-1102").getTicketNumber() == priorityTicket.getTicketNumber(),
                    "CSV load preserves ticket numbers");
        } catch (Exception ex) {
            throw new AssertionError("CSV persistence round-trip failed", ex);
        } finally {
            if (file != null) try { Files.deleteIfExists(file); } catch (Exception ignored) { }
        }
    }

    private static void testCsvPersistenceEscapesNames() {
        Path file = null;
        try {
            file = Files.createTempFile("queueless-clinic-csv-escape", ".csv");
            QueueManager original = new QueueManager();
            String name = "Doe, \"Jane\"";
            original.manageQueue(new Patient(name, "P-1201"));
            CsvDataStore store = new CsvDataStore(file);
            store.save(original);
            QueueManager restored = new QueueManager();
            store.loadInto(restored);
            check(name.equals(restored.findByPatientID("P-1201").getPatient().getName()),
                    "CSV safely preserves commas and quotation marks in names");
        } catch (Exception ex) {
            throw new AssertionError("CSV escaping test failed", ex);
        } finally {
            if (file != null) try { Files.deleteIfExists(file); } catch (Exception ignored) { }
        }
    }

    private static Patient patient(String id) {
        return new Patient("Patient " + id, id);
    }

    private static void addApprovedPriority(QueueManager q, Patient p, String requestId) {
        PriorityRequest request = new PriorityRequest(requestId, p, "Urgent case");
        request.approveRequest(new Nurse("N-TEST", "Test Nurse"));
        q.manageQueue(p, request);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("FAILED: " + message);
        passed++;
        System.out.println("PASS: " + message);
    }

    private static void expect(Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (type.isInstance(ex)) {
                passed++;
                System.out.println("PASS: expected " + type.getSimpleName());
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName() + " but got " + ex, ex);
        }
        throw new AssertionError("Expected " + type.getSimpleName() + " but no exception was thrown.");
    }
}
