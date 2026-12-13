import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public abstract class QueueTicket {
    private static final List<String> VALID_STATUSES =
            List.of("Waiting", "Called", "In Consultation", "Completed", "Cancelled", "No-show");
    private static final Map<String, List<String>> ALLOWED_TRANSITIONS = Map.of(
            "Waiting", List.of("Called", "Cancelled", "No-show"),
            "Called", List.of("In Consultation", "No-show"),
            "In Consultation", List.of("Completed"),
            "Completed", List.of(),
            "Cancelled", List.of(),
            "No-show", List.of());
    private static final Map<String, String> NEXT_CONSULTATION_STEP = Map.of(
            "Called", "In Consultation",
            "In Consultation", "Completed");
    private static int lastTicketNumber = 0;

    private final int ticketNumber;
    private String status;
    private final LocalDateTime queueTime;
    private final Patient patient;

    protected QueueTicket(Patient patient) {
        this(patient, lastTicketNumber + 1, "Waiting", LocalDateTime.now());
    }

    protected QueueTicket(Patient patient, int ticketNumber, String status, LocalDateTime queueTime) {
        if (patient == null) throw new IllegalArgumentException("A ticket needs a patient.");
        if (ticketNumber <= 0) throw new IllegalArgumentException("Ticket number must be positive.");
        if (status == null || !VALID_STATUSES.contains(status)) throw new IllegalArgumentException("Unknown ticket status: " + status);
        if (queueTime == null) throw new IllegalArgumentException("Queue time is required.");
        this.ticketNumber = ticketNumber;
        this.status = status;
        this.queueTime = queueTime;
        this.patient = patient;
        lastTicketNumber = Math.max(lastTicketNumber, ticketNumber);
    }

    public int getTicketNumber() { return ticketNumber; }
    public String getStatus() { return status; }
    public LocalDateTime getQueueTime() { return queueTime; }
    public Patient getPatient() { return patient; }

    // Subclasses override these instead of the manager checking a type or a flag.
    public abstract boolean isPriority();
    public abstract String getTypeLabel();
    // Where this ticket joins the current waiting line (0 = front).
    public abstract int insertPosition(List<QueueTicket> waitingLine);

    // Next consultation status for this ticket, or null if it cannot advance.
    public String nextConsultationStatus() {
        return NEXT_CONSULTATION_STEP.get(status);
    }

    public void updateStatus(String newStatus) {
        if (newStatus == null || !VALID_STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException("Unknown status: " + newStatus);
        }
        if (!ALLOWED_TRANSITIONS.get(status).contains(newStatus)) {
            throw new IllegalArgumentException("Cannot change ticket status from " + status + " to " + newStatus + ".");
        }
        this.status = newStatus;
    }

    public int getPosition(QueueManager manager) {
        if (manager == null) throw new IllegalArgumentException("Queue manager is required.");
        return manager.positionOf(this);
    }
}
