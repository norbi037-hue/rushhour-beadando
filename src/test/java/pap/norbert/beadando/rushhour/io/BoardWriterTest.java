package pap.norbert.beadando.rushhour.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardWriterTest {
    @TempDir
    Path directory;

    @Test
    void savesAndReloadsCurrentPositionsWithBothOrientations() throws IOException {
        Board board = new Board(6, 12)
                .withVehicle(new Vehicle("A", new Position(1, 3), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(4, 8), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("C", new Position(0, 7), 3, Orientation.VERTICAL));
        Path path = directory.resolve("új mappa/pálya.txt");
        new BoardWriter().save(board, path);
        assertEquals(board, new BoardLoader().load(path));
        Board changed = board.move("C", pap.norbert.beadando.rushhour.model.Direction.DOWN, 1);
        new BoardWriter().save(changed, path);
        assertEquals(changed, new BoardLoader().load(path));
    }

    @Test
    void unwritableDestinationIsReportedAndTemporaryFileIsRemoved() throws IOException {
        Path destination = Files.createDirectory(directory.resolve("folder"));
        assertThrows(IOException.class, () -> new BoardWriter().save(new Board(6, 12), destination));
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count());
        }
        assertTrue(Files.isDirectory(destination));
    }
}
