import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QueueManager {
    private static final int MAX_QUEUE_SIZE = 10;
    private final List<QueueTicket> queueList = new ArrayList<>();
    private final List<QueueTicket> allTickets = new ArrayList<>();

    public QueueManager() { }

    public List<QueueTicket> getQueueList() { return Collections.unmodifiableList(queueList); }

    public QueueTicket manageQueue(Patient patient) {
        validateCanAdd(patient);
        QueueTicket t = new QueueTicket(patient, false);
        queueList.add(t);
        allTickets.add(t);
        patient.assignTicket(t);
        return t;
    }

    public QueueTicket manageQueue(Patient patient, PriorityRequest request) {
        validateCanAdd(patient);
        if (request == null) throw new IllegalArgumentException("Priority request is required.");
        if (request.getPatient() != patient) throw new IllegalArgumentException("Priority request must belong to this patient.");
        if (!"Approved".equals(request.getStatus())) return manageQueue(patient);
        QueueTicket t = new QueueTicket(patient, true);
        int index = 0;
        while (index < queueList.size() && queueList.get(index).isPriority()) index++;
        queueList.add(index, t);
        allTickets.add(t);
        patient.assignTicket(t);
        return t;
    }

    private void validateCanAdd(Patient patient) {
        if (patient == null) throw new IllegalArgumentException("Patient is required.");
        if (queueList.size() >= MAX_QUEUE_SIZE) throw new IllegalStateException("Queue is full.");
        if (patient.getTicket() != null) throw new IllegalArgumentException("Patient already has a ticket.");
    }

    public boolean checkAvailability() { return queueList.size() < MAX_QUEUE_SIZE; }

    public QueueTicket processNext() {
        if (queueList.isEmpty() || findActive() != null) return null;
        QueueTicket t = queueList.remove(0);
        t.updateStatus("Called");
        return t;
    }

    public void updateStatus(QueueTicket ticket, String status) {
        if (ticket == null) throw new IllegalArgumentException("Ticket is required.");
        if (!allTickets.contains(ticket)) throw new IllegalArgumentException("Ticket is not managed by this queue.");
        ticket.updateStatus(status);
    }

    public boolean markCancelled(QueueTicket ticket) { return leaveQueue(ticket, "Cancelled"); }
    public boolean markNoShow(QueueTicket ticket) { return leaveQueue(ticket, "No-show"); }

    private boolean leaveQueue(QueueTicket ticket, String newStatus) {
        if (ticket == null || !allTickets.contains(ticket)) return false;
        if (!"Waiting".equals(ticket.getStatus())) return false;
        if (!queueList.remove(ticket)) return false;
        ticket.updateStatus(newStatus);
        return true;
    }

    public QueueTicket findByPatientID(String patientID) {
        if (patientID == null || patientID.isBlank()) return null;
        for (QueueTicket t : allTickets) {
            if (t.getPatient().getPatientID().equalsIgnoreCase(patientID.trim())) return t;
        }
        return null;
    }

    public QueueTicket findActive() {
        for (QueueTicket t : allTickets) {
            if (t.getStatus().equals("Called") || t.getStatus().equals("In Consultation")) return t;
        }
        return null;
    }

    public int positionOf(QueueTicket ticket) {
        if (ticket == null) return 0;
        int index = queueList.indexOf(ticket);
        return index < 0 ? 0 : index + 1;
    }
    public int waitingCount() { return queueList.size(); }
    public int totalRegistered() { return allTickets.size(); }

    public int countByStatus(String status) {
        if (status == null || status.isBlank()) throw new IllegalArgumentException("Status is required.");
        int n = 0;
        for (QueueTicket t : allTickets) if (t.getStatus().equals(status)) n++;
        return n;
    }
}
