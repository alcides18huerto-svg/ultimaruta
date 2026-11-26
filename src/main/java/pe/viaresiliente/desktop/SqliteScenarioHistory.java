package pe.viaresiliente.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import pe.viaresiliente.roads.SimulationService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Local SQLite history. The legacy JSON file is imported once and is never modified. */
final class SqliteScenarioHistory {
    private final Path database;
    private final Path legacy;
    private final ObjectMapper mapper = new ObjectMapper();

    SqliteScenarioHistory(Path database, Path legacy) {
        this.database = database.toAbsolutePath();
        this.legacy = legacy;
    }

    private Connection open() throws SQLException, IOException {
        Files.createDirectories(database.getParent());
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
        try {
            try (var statement = connection.createStatement()) {
                statement.execute("PRAGMA busy_timeout=5000");
                statement.execute("CREATE TABLE IF NOT EXISTS scenario_history (id TEXT PRIMARY KEY, date TEXT NOT NULL, scenario TEXT NOT NULL, network_version TEXT NOT NULL, result_json TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS history_metadata (key TEXT PRIMARY KEY, value TEXT NOT NULL)");
            }
            importLegacy(connection);
            return connection;
        } catch (SQLException | IOException error) {
            try { connection.close(); } catch (SQLException close) { error.addSuppressed(close); }
            throw error;
        }
    }

    private void importLegacy(Connection connection) throws SQLException, IOException {
        try (var statement = connection.prepareStatement("SELECT 1 FROM history_metadata WHERE key = ?")) {
            statement.setString(1, "legacy_json_imported");
            try (ResultSet result = statement.executeQuery()) { if (result.next()) return; }
        }
        List<ScenarioHistory.Entry> entries = legacy == null ? List.of() : new ScenarioHistory(legacy).list();
        connection.setAutoCommit(false);
        try {
            for (var entry : entries) insert(connection, entry);
            try (var statement = connection.prepareStatement("INSERT OR IGNORE INTO history_metadata(key,value) VALUES(?,?)")) {
                statement.setString(1, "legacy_json_imported"); statement.setString(2, Instant.now().toString()); statement.executeUpdate();
            }
            connection.commit();
        } catch (SQLException | IOException error) {
            try { connection.rollback(); } catch (SQLException rollback) { error.addSuppressed(rollback); }
            throw error;
        } finally { connection.setAutoCommit(true); }
    }

    private void insert(Connection connection, ScenarioHistory.Entry entry) throws SQLException, IOException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT OR IGNORE INTO scenario_history(id,date,scenario,network_version,result_json) VALUES(?,?,?,?,?)")) {
            statement.setString(1, entry.id()); statement.setString(2, entry.date()); statement.setString(3, entry.scenario());
            statement.setString(4, entry.networkVersion()); statement.setString(5, mapper.writeValueAsString(entry.result())); statement.executeUpdate();
        }
    }

    List<ScenarioHistory.Entry> list() throws IOException {
        try (Connection connection = open(); var statement = connection.prepareStatement("SELECT id,date,scenario,network_version,result_json FROM scenario_history ORDER BY date,id");
             ResultSet rows = statement.executeQuery()) {
            List<ScenarioHistory.Entry> entries = new ArrayList<>();
            while (rows.next()) entries.add(new ScenarioHistory.Entry(rows.getString(1), rows.getString(2), rows.getString(3), rows.getString(4),
                    mapper.readValue(rows.getString(5), SimulationService.ScenarioResult.class)));
            return List.copyOf(entries);
        } catch (SQLException error) { throw new IOException("Could not read SQLite scenario history", error); }
    }

    void save(String scenario, SimulationService.ScenarioResult result) throws IOException {
        var entry = new ScenarioHistory.Entry(UUID.randomUUID().toString(), Instant.now().toString(), scenario, "red-sintetica-1", result);
        try (Connection connection = open()) { insert(connection, entry); }
        catch (SQLException error) { throw new IOException("Could not save SQLite scenario history", error); }
    }
}
