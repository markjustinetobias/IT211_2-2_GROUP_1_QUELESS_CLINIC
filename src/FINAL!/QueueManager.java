import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QueueManager {
    private final int maxQueueSize;
    private final List<QueueTicket> queueList = new ArrayList<>();
    private final List<QueueTicket> allTickets = new ArrayList<>();

    public QueueManager() { this(10); }

    public QueueManager(int maxQueueSize) {
        if (maxQueueSize <= 0) throw new IllegalArgumentException("Queue capacity must be greater than zero.");
        this.maxQueueSize = maxQueueSize;
    }

    public int getMaxQueueSize() { return maxQueueSize; }

    public List<QueueTicket> getQueueList() { return Collections.unmodifiableList(new ArrayList<>(queueList)); }

    public List<QueueTicket> getAllTickets() { return Collections.unmodifiableList(new ArrayList<>(allTickets)); }

    public QueueTicket manageQueue(Patient patient) {
        validateCanAdd(patient);
        return enqueue(new RegularTicket(patient));
    }

    public QueueTicket manageQueue(Patient patient, PriorityRequest request) {
        validateCanAdd(patient);
        if (request == null) throw new IllegalArgumentException("Priority request is required.");
        if (request.getPatient() != patient) throw new IllegalArgumentException("Priority request must belong to this patient.");
        return enqueue(request.createTicket());
    }

    // The ticket decides where it goes in line (overridden insertPosition).
    private QueueTicket enqueue(QueueTicket t) {
        queueList.add(t.insertPosition(queueList), t);
        allTickets.add(t);
        t.getPatient().assignTicket(t);
        return t;
    }

    private void validateCanAdd(Patient patient) {
        if (patient == null) throw new IllegalArgumentException("Patient is required.");
        if (queueList.size() >= maxQueueSize) throw new QueueFullException("Queue is full (capacity: " + maxQueueSize + ").");
        if (patient.getTicket() != null) throw new IllegalArgumentException("Patient already has a ticket.");
    }

    /** Restores one persisted ticket. Waiting records must be supplied in saved queue order. */
    void restoreTicket(Patient patient, String ticketType, int ticketNumber, String status,
                       java.time.LocalDateTime queueTime) {
        if (patient == null) throw new IllegalArgumentException("Patient is required.");
        if (ticketType == null || status == null || queueTime == null)
            throw new IllegalArgumentException("Ticket type, status, and queue time are required.");
        if (patient.getTicket() != null) throw new IllegalArgumentException("Patient already has a ticket.");
        QueueTicket ticket;
        if ("Priority".equalsIgnoreCase(ticketType))
            ticket = new PriorityTicket(patient, ticketNumber, status, queueTime);
        else if ("Regular".equalsIgnoreCase(ticketType))
            ticket = new RegularTicket(patient, ticketNumber, status, queueTime);
        else throw new IllegalArgumentException("Unknown ticket type: " + ticketType);
        if ("Waiting".equals(status) && queueList.size() >= maxQueueSize)
            throw new QueueFullException("Saved waiting queue exceeds configured capacity.");
        allTickets.add(ticket);
        if ("Waiting".equals(status)) queueList.add(ticket);
        patient.assignTicket(ticket);
    }

    public boolean checkAvailability() { return queueList.size() < maxQueueSize; }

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
