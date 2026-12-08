package pap.norbert.beadando.rushhour.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Score;

public final class JdbcScoreRepository implements ScoreRepository {
    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcScoreRepository.class);
    private final String url;

    public JdbcScoreRepository(Path file) {
        Path absolute = file.toAbsolutePath();
        url = "jdbc:sqlite:" + absolute;
        try {
            Files.createDirectories(absolute.getParent());
            try (Connection connection = connect(); var statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS scores (
                            player_name TEXT PRIMARY KEY NOT NULL,
                            wins INTEGER NOT NULL CHECK (wins >= 0)
                        )
                        """);
            }
            LOGGER.info("Eredményadatbázis megnyitva: {}", absolute);
        } catch (IOException | SQLException exception) {
            throw failure("Az eredményadatbázis nem nyitható meg.", exception);
        }
    }

    @Override
    public void recordWin(Player player) {
        String sql = """
                INSERT INTO scores (player_name, wins) VALUES (?, 1)
                ON CONFLICT(player_name) DO UPDATE SET wins = wins + 1
                """;
        try (Connection connection = connect(); var statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.name());
            statement.executeUpdate();
            LOGGER.info("Győzelem elmentve: {}", player.name());
        } catch (SQLException exception) {
            throw failure("A győzelem mentése nem sikerült.", exception);
        }
    }

    @Override
    public List<Score> findAll() {
        String sql = "SELECT player_name, wins FROM scores ORDER BY wins DESC, player_name ASC";
        try (Connection connection = connect(); var statement = connection.prepareStatement(sql);
                var results = statement.executeQuery()) {
            List<Score> scores = new ArrayList<>();
            while (results.next()) {
                scores.add(new Score(results.getString("player_name"), results.getLong("wins")));
            }
            return List.copyOf(scores);
        } catch (SQLException exception) {
            throw failure("Az eredménytábla nem olvasható.", exception);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private ScoreStorageException failure(String message, Exception exception) {
        LOGGER.error(message, exception);
        return new ScoreStorageException(message, exception);
    }
}
