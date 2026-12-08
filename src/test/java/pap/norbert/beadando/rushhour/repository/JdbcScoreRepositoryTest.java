package pap.norbert.beadando.rushhour.repository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Score;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcScoreRepositoryTest {
    @TempDir
    Path directory;

    @Test
    void persistsAndAccumulatesWinsAcrossRepositoryInstances() {
        Path file = directory.resolve("nested/scores.db");
        var first = new JdbcScoreRepository(file);
        assertTrue(first.findAll().isEmpty());
        first.recordWin(new Player("Norbi"));
        first.recordWin(new Player("Anna"));
        var second = new JdbcScoreRepository(file);
        second.recordWin(new Player("Norbi"));
        assertEquals(List.of(new Score("Norbi", 2), new Score("Anna", 1)), second.findAll());
    }

    @Test
    void playerNamesAreBoundAsDataAndTiesHaveStableOrder() {
        var repository = new JdbcScoreRepository(directory.resolve("scores.db"));
        String specialName = "Őri '); DROP TABLE scores; --";
        repository.recordWin(new Player(specialName));
        repository.recordWin(new Player("Bela"));
        repository.recordWin(new Player("Anna"));
        assertEquals(List.of(new Score("Anna", 1), new Score("Bela", 1), new Score(specialName, 1)),
                repository.findAll());
    }

    @Test
    void unusableDatabasePathIsReported() {
        assertThrows(ScoreStorageException.class, () -> new JdbcScoreRepository(directory));
    }

    @Test
    void readAndWriteFailuresAreReportedInsteadOfPretendingToSave() throws Exception {
        Path file = directory.resolve("scores.db");
        var repository = new JdbcScoreRepository(file);
        Files.delete(file);
        Files.createDirectory(file);
        assertThrows(ScoreStorageException.class, () -> repository.recordWin(new Player("Norbi")));
        assertThrows(ScoreStorageException.class, repository::findAll);
    }
}
