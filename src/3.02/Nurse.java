/** Nurse: handles triage (approving priority requests) and calling patients, but does not run consultations. */
public class Nurse extends ClinicStaff {
    public Nurse(String staffID, String name) {
        super(staffID, name);
    }

    @Override
    public String getRole() { return "Nurse"; }

    @Override
    public boolean canConsult() { return false; }
}
