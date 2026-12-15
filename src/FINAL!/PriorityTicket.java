import java.util.List;

/** Approved-priority ticket: joins after other priority tickets but ahead of regular ones. */
public class PriorityTicket extends QueueTicket {
    public PriorityTicket(Patient patient) {
        super(patient);
    }

    PriorityTicket(Patient patient, int ticketNumber, String status, java.time.LocalDateTime queueTime) {
        super(patient, ticketNumber, status, queueTime);
    }

    @Override
    public boolean isPriority() { return true; }

    @Override
    public String getTypeLabel() { return "Priority"; }

    @Override
    public int insertPosition(List<QueueTicket> waitingLine) {
        int index = 0;
        while (index < waitingLine.size() && waitingLine.get(index).isPriority()) index++;
        return index;
    }
}
