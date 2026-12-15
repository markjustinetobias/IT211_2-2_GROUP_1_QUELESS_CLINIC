/** Raised when a patient is registered while the waiting queue is at capacity. */
public class QueueFullException extends IllegalStateException {
    public QueueFullException(String message) { super(message); }
}
