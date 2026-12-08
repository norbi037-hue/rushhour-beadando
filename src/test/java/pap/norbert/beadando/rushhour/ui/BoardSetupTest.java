package pap.norbert.beadando.rushhour.ui;

import java.util.Scanner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.GameState;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardSetupTest {
    @TempDir
    Path directory;

    @Test
    void missingFileStartsValidGeneratedBoard() {
        try (Scanner scanner = new Scanner("3\n" + directory.resolve("missing.txt") + "\n")) {
            Board board = new BoardSetup(scanner).readBoard();
            assertEquals(6, board.getRows());
            assertEquals(12, board.getColumns());
            assertDoesNotThrow(() -> new GameState(board));
        }
    }

    @ParameterizedTest
    @CsvSource({"5,12", "6,11"})
    void rejectsSmallImportedBoardAndAllowsRetry(int rows, int columns) throws IOException {
        Path path = directory.resolve("small.txt");
        Files.writeString(path, rows + " " + columns + "\nA 1 1 2 H\nB 2 1 2 H\n");
        try (Scanner scanner = new Scanner("3\n" + path + "\n1\n")) {
            Board board = new BoardSetup(scanner).readBoard();
            assertEquals(6, board.getRows());
            assertEquals(12, board.getColumns());
            assertTrue(board.getVehicles().size() >= 6);
        }
    }

    @Test
    void customSizeHasBothHeroesAndRandomTraffic() {
        try (Scanner scanner = new Scanner("2\n9\n17\n")) {
            Board board = new BoardSetup(scanner).readBoard();
            assertEquals(9, board.getRows());
            assertEquals(17, board.getColumns());
            assertTrue(board.getVehicles().size() >= 6);
            assertDoesNotThrow(() -> new GameState(board));
        }
    }

    @Test
    void retriesDimensionsUntilBothMinimumsAreMet() {
        try (Scanner scanner = new Scanner("2\n0\n-1\n5\n6\n11\nabc\n1.5\n12\n")) {
            Board board = new BoardSetup(scanner).readBoard();
            assertEquals(6, board.getRows());
            assertEquals(12, board.getColumns());
            assertDoesNotThrow(() -> new GameState(board));
        }
    }
}
