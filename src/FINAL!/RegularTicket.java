import java.util.List;

/** Normal ticket: joins at the back of the waiting line. */
public class RegularTicket extends QueueTicket {
    public RegularTicket(Patient patient) {
        super(patient);
    }

    RegularTicket(Patient patient, int ticketNumber, String status, java.time.LocalDateTime queueTime) {
        super(patient, ticketNumber, status, queueTime);
    }

    @Override
    public boolean isPriority() { return false; }

    @Override
    public String getTypeLabel() { return "Regular"; }

    @Override
    public int insertPosition(List<QueueTicket> waitingLine) {
        return waitingLine.size();
    }
}
