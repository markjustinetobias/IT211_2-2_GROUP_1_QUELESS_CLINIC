public class Patient {
    private final String name;
    private final String patientID;
    private QueueTicket ticket;

    public Patient(String name, String patientID) {
        if (name == null || name.isBlank() || patientID == null || patientID.isBlank()) {
            throw new IllegalArgumentException("Name and patient ID are required.");
        }
        this.name = name.trim();
        this.patientID = patientID.trim();
    }

    public String getName() { return name; }
    public String getPatientID() { return patientID; }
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
