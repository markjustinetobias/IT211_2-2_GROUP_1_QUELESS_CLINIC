public class Patient extends Person {
    private QueueTicket ticket;

    public Patient(String name, String patientID) {
        super(patientID, name);
    }

    public String getPatientID() { return getId(); }
    public QueueTicket getTicket() { return ticket; }

    public QueueTicket requestQueue(QueueManager manager) {
        if (manager == null) throw new IllegalArgumentException("Queue manager is required.");
        return manager.manageQueue(this);
    }

    void assignTicket(QueueTicket ticket) {
        if (ticket == null || ticket.getPatient() != this) throw new IllegalArgumentException("Valid patient ticket required.");
        if (this.ticket != null) throw new IllegalStateException("Patient already has a ticket.");
        this.ticket = ticket;
    }

    public String checkStatus() {
        return ticket == null ? "Not in queue" : ticket.getStatus();
    }
}
