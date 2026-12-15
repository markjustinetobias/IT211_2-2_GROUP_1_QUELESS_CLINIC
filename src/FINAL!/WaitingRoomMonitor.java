public class WaitingRoomMonitor {
    private int currentOccupancy = 0;
    private final int capacity;

    public WaitingRoomMonitor(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be greater than zero.");
        this.capacity = capacity;
    }

    public int getCurrentOccupancy() { return currentOccupancy; }
    public int getCapacity() { return capacity; }

    /** Restores the number of patients already waiting when loading saved clinic data. */
    void restoreOccupancy(int occupancy) {
        if (occupancy < 0) throw new IllegalArgumentException("Occupancy cannot be negative.");
        currentOccupancy = occupancy;
    }

    public void patientArrived() {
        if (currentOccupancy == Integer.MAX_VALUE) throw new IllegalStateException("Occupancy counter overflow.");
        currentOccupancy++;
    }

    public void patientLeft() {
        if (currentOccupancy <= 0) throw new IllegalStateException("Occupancy cannot be negative.");
        currentOccupancy--;
    }

    // Capacity is a monitoring threshold, not a registration limit.
    public boolean monitorOccupancy() { return currentOccupancy > capacity; }

    public void alertStaff() {
        System.out.println("ALERT: Waiting room is overcrowded (" + currentOccupancy + "/" + capacity + ").");
    }
}
