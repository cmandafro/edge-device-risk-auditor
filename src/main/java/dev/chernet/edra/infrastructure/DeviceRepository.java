package dev.chernet.edra.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.chernet.edra.domain.Device;
import dev.chernet.edra.domain.ScanResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores the device inventory and scan history in a SQLite database file. Running configurations
 * are never stored; a saved result keeps only the scores and the names of the checks.
 */
public class DeviceRepository implements AutoCloseable {

    private static final String SCHEMA_DEVICES = """
            CREATE TABLE IF NOT EXISTS devices (
                hostname TEXT PRIMARY KEY,
                address TEXT NOT NULL,
                credential_ref TEXT NOT NULL,
                exposure INTEGER NOT NULL)""";
    private static final String SCHEMA_RESULTS = """
            CREATE TABLE IF NOT EXISTS results (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                hostname TEXT NOT NULL,
                scanned_at TEXT NOT NULL,
                state TEXT NOT NULL,
                status TEXT NOT NULL,
                score INTEGER NOT NULL,
                grade TEXT,
                findings TEXT NOT NULL)""";

    private final Connection connection;
    private final ObjectMapper json = new ObjectMapper();

    /** Opens the database, creating the file and tables on first use. */
    public DeviceRepository(String jdbcUrl) throws SQLException {
        connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute(SCHEMA_DEVICES);
            statement.execute(SCHEMA_RESULTS);
        }
    }

    /** Adds a device; throws if a device with the same hostname is already saved. */
    public synchronized void save(Device device) throws SQLException {
        String sql = "INSERT INTO devices (hostname, address, credential_ref, exposure) VALUES (?, ?, ?, ?)";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            insert.setString(1, device.hostname());
            insert.setString(2, device.address());
            insert.setString(3, device.credentialRef());
            insert.setInt(4, device.exposure());
            insert.executeUpdate();
        }
    }

    /** Returns every saved device, sorted by hostname. */
    public synchronized List<Device> findAll() throws SQLException {
        List<Device> devices = new ArrayList<>();
        String sql = "SELECT hostname, address, credential_ref, exposure FROM devices ORDER BY hostname";
        try (Statement query = connection.createStatement(); ResultSet rows = query.executeQuery(sql)) {
            while (rows.next()) {
                devices.add(new Device(rows.getString(1), rows.getString(2), rows.getString(3),
                        rows.getInt(4)));
            }
        }
        return devices;
    }

    /** Records one device's result, timestamped now, so later scans can be compared with it. */
    public synchronized void saveResult(ScanResult result) throws SQLException {
        String sql = "INSERT INTO results (hostname, scanned_at, state, status, score, grade, findings)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            insert.setString(1, result.device().hostname());
            insert.setString(2, Instant.now().toString());
            insert.setString(3, result.device().state().name());
            insert.setString(4, result.status().name());
            insert.setInt(5, result.score());
            insert.setString(6, result.grade() == null ? null : result.grade().name());
            insert.setString(7, toJson(result));
            insert.executeUpdate();
        }
    }

    @Override
    public synchronized void close() throws SQLException {
        connection.close();
    }

    private String toJson(ScanResult result) throws SQLException {
        try {
            return json.writeValueAsString(result.findings());
        } catch (JsonProcessingException e) {
            throw new SQLException("could not store findings for " + result.device().hostname(), e);
        }
    }
}