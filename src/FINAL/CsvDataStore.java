import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Saves and restores clinic tickets between application runs using a CSV file. */
public class CsvDataStore {
    public static final String DEFAULT_FILE = "data/queueless_clinic.csv";
    private static final String HEADER = "ticketNumber,patientId,patientName,ticketType,status,queueTime,queuePosition";
    private final Path file;

    public CsvDataStore() { this(Paths.get(DEFAULT_FILE)); }

    public CsvDataStore(Path file) {
        if (file == null) throw new IllegalArgumentException("CSV file path is required.");
        this.file = file;
    }

    public Path getFile() { return file; }

    public void save(QueueManager manager) throws IOException {
        if (manager == null) throw new IllegalArgumentException("Queue manager is required.");
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);

        List<QueueTicket> tickets = new ArrayList<>(manager.getAllTickets());
        tickets.sort(Comparator.comparingInt(t -> {
            int position = manager.positionOf(t);
            return position == 0 ? Integer.MAX_VALUE : position;
        }));
        // Waiting tickets are written in queue order; non-waiting tickets follow in registration order.
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (QueueTicket ticket : tickets) {
                int position = manager.positionOf(ticket);
                writer.write(csv(Integer.toString(ticket.getTicketNumber()))); writer.write(',');
                writer.write(csv(ticket.getPatient().getPatientID())); writer.write(',');
                writer.write(csv(ticket.getPatient().getName())); writer.write(',');
                writer.write(csv(ticket.getTypeLabel())); writer.write(',');
                writer.write(csv(ticket.getStatus())); writer.write(',');
                writer.write(csv(ticket.getQueueTime().toString())); writer.write(',');
                writer.write(csv(Integer.toString(position)));
                writer.newLine();
            }
        }
    }

    /** Loads records into an empty manager. Missing files are treated as a first run. */
    public int loadInto(QueueManager manager) throws IOException {
        if (manager == null) throw new IllegalArgumentException("Queue manager is required.");
        if (!Files.exists(file)) return 0;
        List<StoredTicket> records = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) return 0;
            if (!HEADER.equals(header.trim())) throw new IOException("Unexpected CSV header in " + file);
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;
                try {
                    List<String> fields = parseCsv(line);
                    if (fields.size() != 7) throw new IllegalArgumentException("Expected 7 columns.");
                    records.add(new StoredTicket(
                            Integer.parseInt(fields.get(0)), fields.get(1), fields.get(2),
                            fields.get(3), fields.get(4), LocalDateTime.parse(fields.get(5)),
                            Integer.parseInt(fields.get(6))));
                } catch (RuntimeException ex) {
                    throw new IOException("Invalid CSV data at line " + lineNumber + ": " + ex.getMessage(), ex);
                }
            }
        }
        records.sort(Comparator.comparingInt(StoredTicket::positionOrder));
        int maxPatientNumber = 0;
        for (StoredTicket record : records) {
            Patient patient = new Patient(record.patientName, record.patientId);
            manager.restoreTicket(patient, record.ticketType, record.ticketNumber, record.status, record.queueTime);
            if (record.patientId.matches("(?:RP|PP|P)-\\d+")) {
                int prefixLength = record.patientId.indexOf('-') + 1;
                maxPatientNumber = Math.max(maxPatientNumber,
                        Integer.parseInt(record.patientId.substring(prefixLength)));
            }
        }
        return maxPatientNumber;
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r"))
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        return safe;
    }

    private static List<String> parseCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"'); i++;
                } else if (c == '"') quoted = false;
                else field.append(c);
            } else if (c == ',' ) {
                fields.add(field.toString()); field.setLength(0);
            } else if (c == '"' && field.length() == 0) quoted = true;
            else field.append(c);
        }
        if (quoted) throw new IllegalArgumentException("Unclosed quoted field.");
        fields.add(field.toString());
        return fields;
    }

    private record StoredTicket(int ticketNumber, String patientId, String patientName,
                                String ticketType, String status, LocalDateTime queueTime,
                                int position) {
        int positionOrder() { return position > 0 ? position : Integer.MAX_VALUE; }
    }
}
