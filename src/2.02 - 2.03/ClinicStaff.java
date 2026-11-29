public class ClinicStaff {
    private final String staffID;
    private final String name;

    public ClinicStaff(String staffID, String name) {
        if (staffID == null || staffID.isBlank() || name == null || name.isBlank())
            throw new IllegalArgumentException("Staff ID and name are required.");
        this.staffID = staffID.trim();
        this.name = name.trim();
    }

    public String getStaffID() { return staffID; }
    public String getName() { return name; }

    public QueueTicket callPatient(QueueManager manager) {
        if (manager == null) throw new IllegalArgumentException("Queue manager is required.");
        return manager.processNext();
    }

    public void updateConsultation(QueueManager manager, QueueTicket ticket, String status) {
        if (manager == null || ticket == null) throw new IllegalArgumentException("Manager and ticket are required.");
        manager.updateStatus(ticket, status);
    }

    public String advanceConsultation(QueueManager manager, QueueTicket ticket) {
        if (manager == null || ticket == null) throw new IllegalArgumentException("Manager and ticket are required.");
        String next;
        if ("Called".equals(ticket.getStatus())) next = "In Consultation";
        else if ("In Consultation".equals(ticket.getStatus())) next = "Completed";
        else return null;
        manager.updateStatus(ticket, next);
        return next;
    }

    public boolean markNoShow(QueueManager manager, QueueTicket ticket) {
        if (manager == null) throw new IllegalArgumentException("Queue manager is required.");
        return manager.markNoShow(ticket);
    }

    public boolean approvePriority(PriorityRequest request) {
        if (request == null) throw new IllegalArgumentException("Priority request is required.");
        if (request.getReason() != null && !request.getReason().isBlank()) {
            request.approveRequest(this);
            return true;
        }
        request.rejectRequest(this);
        return false;
    }
}
