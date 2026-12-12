public class PriorityRequest {
    private final String requestID;
    private final String reason;
    private String status;
    private final Patient patient;
    private ClinicStaff approvedBy;

    public PriorityRequest(String requestID, Patient patient, String reason) {
        if (requestID == null || requestID.isBlank() || patient == null) {
            throw new IllegalArgumentException("Request ID and patient are required.");
        }
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Priority reason is required.");
        this.requestID = requestID.trim();
        this.patient = patient;
        this.reason = reason.trim();
        this.status = "Pending";
    }

    public String getRequestID() { return requestID; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public Patient getPatient() { return patient; }
    public ClinicStaff getApprovedBy() { return approvedBy; }

    public void approveRequest(ClinicStaff staff) {
        validateDecision(staff);
        if (!"Nurse".equals(staff.getRole())) throw new IllegalArgumentException("Only a nurse can approve a priority request.");
        this.status = "Approved";
        this.approvedBy = staff;
    }

    public void rejectRequest(ClinicStaff staff) {
        validateDecision(staff);
        if (!"Nurse".equals(staff.getRole())) throw new IllegalArgumentException("Only a nurse can reject a priority request.");
        this.status = "Rejected";
        this.approvedBy = staff;
    }

    // The request decides which ticket the patient gets; the manager just enqueues it.
    public QueueTicket createTicket() {
        return "Approved".equals(status) ? new PriorityTicket(patient) : new RegularTicket(patient);
    }

    private void validateDecision(ClinicStaff staff) {
        if (staff == null) throw new IllegalArgumentException("Staff member is required.");
        if (!"Pending".equals(status)) throw new IllegalStateException("Request has already been decided.");
    }
}
