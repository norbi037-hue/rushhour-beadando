package pap.norbert.beadando.rushhour.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Position;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardLoaderTest {
    @TempDir
    Path directory;
    private final BoardLoader loader = new BoardLoader();

    private Path file(String content) throws IOException {
        Path path = directory.resolve("pálya szóközzel.txt");
        Files.writeString(path, content);
        return path;
    }

    @Test
    void loadsBomCommentsWhitespaceAndCaseInsensitiveVehicleData() throws IOException {
        var board = loader.load(file("\uFEFF# komment\n\n6 12 # méret\n  a  2  3  2 h\nb 4 8 3 v\n"));
        assertEquals(6, board.getRows());
        assertEquals(12, board.getColumns());
        assertEquals(2, board.getVehicles().size());
        assertEquals("A", board.getVehicles().getFirst().id());
        assertEquals(new Position(1, 2), board.getVehicles().getFirst().position());
        assertEquals(Orientation.VERTICAL, board.getVehicles().get(1).orientation());
    }

    @Test
    void loadsBundledDefaultBoard() throws IOException {
        var board = loader.loadDefault();
        assertEquals(6, board.getRows());
        assertEquals(12, board.getColumns());
        assertEquals(6, board.getVehicles().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "# csak komment\n", "6", "6 12 extra", "0 12", "-1 12",
            "6 1.5", "2147483648 12", "sok 12", "6 12\nA 1 1 2",
            "6 12\n. 1 1 2 H", "6 12\nA 1 1 2 X", "6 12\nA 0 1 2 H",
            "6 12\nA 1 1 -2 H", "6 12\nA 1 12 2 H", "6 12\nA 1 1 2 H\na 3 3 2 H",
            "6 12\nA 1 1 2 H\nB 1 2 2 V"})
    void invalidFileIsRejectedInsteadOfReturningPartialBoard(String content) throws IOException {
        Path path = file(content);
        IOException error = assertThrows(IOException.class, () -> loader.load(path));
        if (content.contains("\nA") || content.contains("\n.")) {
            assertTrue(error.getMessage().contains("sor:"));
            assertNotNull(error.getCause());
        }
    }

    @Test
    void nonexistentFileIsReportedAsIoError() {
        assertThrows(IOException.class, () -> loader.load(directory.resolve("missing.txt")));
    }
}
