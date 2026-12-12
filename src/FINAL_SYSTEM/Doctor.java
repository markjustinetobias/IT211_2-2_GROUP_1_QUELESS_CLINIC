/** Doctor: runs consultations (Called -> In Consultation -> Completed). */
public class Doctor extends ClinicStaff {
    public Doctor(String staffID, String name) {
        super(staffID, name);
    }

    @Override
    public String getRole() { return "Doctor"; }

    @Override
    public boolean canConsult() { return true; }
}
