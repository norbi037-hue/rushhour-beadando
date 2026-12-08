package pap.norbert.beadando.rushhour.game;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.io.IOException;
import pap.norbert.beadando.rushhour.io.BoardLoader;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Vehicle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameEngineTest {
    @TempDir
    Path directory;

    @Test
    void saveKeepsCurrentPlayerAndPersistsBoardAfterMove() throws IOException {
        Path path = directory.resolve("current board.txt");
        String output = run("a d 1\nsave \"" + path + "\"\nb a 1\nexit\n");
        assertTrue(output.contains("Pálya elmentve:"));
        assertEquals(new Position(0, 1), new BoardLoader().load(path).getVehicles().getFirst().position());
        assertEquals(List.of("1. játékos (Norbi)", "2. játékos (Anna)",
                "2. játékos (Anna)", "1. játékos (Norbi)"), turns(output));
    }

    @Test
    void failedSaveKeepsCurrentPlayerAndGameCanContinue() {
        String output = run("save " + directory + "\na d 1\nexit\n");
        assertTrue(output.contains("A mentés nem sikerült:"));
        assertEquals(List.of("1. játékos (Norbi)", "1. játékos (Norbi)", "2. játékos (Anna)"), turns(output));
    }

    private String run(String input) {
        Board board = new Board(2, 6).withVehicle(
                new Vehicle("A", new Position(0, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(1, 4), 2, Orientation.HORIZONTAL));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(input);
                PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new GameEngine(board, List.of(new Player("Norbi"), new Player("Anna")),
                    scanner, output).start();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void invalidMoveDoesNotChangeBoardAndNextMoveCanSucceed() {
        String output = run("A bal 1\nA jobb 2\nExIt\nA bal 1\n");
        assertTrue(output.contains("Érvénytelen lépés:"));
        assertTrue(output.contains(". . A A . ."));
        assertTrue(output.contains("Kilépés."));
        assertFalse(output.contains(". A A . . ."));
    }

    @Test
    void inputEndingAfterMoveStopsCleanly() {
        String output = run("A jobb 1\n");
        assertTrue(output.contains(". A A . . ."));
        assertTrue(output.contains("A bemenet véget ért"));
    }

    @Test
    void successfulMovesAlternatePlayers() {
        String output = run("A d 1\nB A 1\nexit\n");
        assertEquals(List.of("1. játékos (Norbi)", "2. játékos (Anna)", "1. játékos (Norbi)"),
                turns(output));
    }

    @Test
    void malformedAndBlockedMovesKeepCurrentPlayer() {
        String output = run("hibás\nA bal 1\nA jobb 1\nA fel 1\nexit\n");
        assertEquals(List.of("1. játékos (Norbi)", "1. játékos (Norbi)",
                "1. játékos (Norbi)", "2. játékos (Anna)", "2. játékos (Anna)"), turns(output));
    }

    @Test
    void exitDoesNotStartAnotherTurn() {
        assertEquals(List.of("1. játékos (Norbi)"), turns(run("exit\nA jobb 1\n")));
    }

    @Test
    void opponentsCarIsRejectedWithoutLosingTurn() {
        String output = run("b a 1\na d 1\na a 1\nb a 1\nexit\n");
        assertTrue(output.contains("Az ellenfél céljárművét nem mozgathatod."));
        assertEquals(List.of("1. játékos (Norbi)", "1. játékos (Norbi)",
                "2. játékos (Anna)", "2. játékos (Anna)", "1. játékos (Norbi)"), turns(output));
    }

    @Test
    void firstPlayerWinsWhenCarFullyExitsAndNoMoreCommandsAreRead() {
        String output = run("a jobb 20\na bal 1\n");
        assertTrue(output.contains("Győztes: Norbi!"));
        assertEquals(List.of("1. játékos (Norbi)"), turns(output));
        assertFalse(output.contains("Érvénytelen lépés"));
    }

    @Test
    void secondPlayerCanWinOnTheirTurn() {
        String output = run("a D 1\nb a 6\n");
        assertTrue(output.contains("Győztes: Anna!"));
        assertEquals(List.of("1. játékos (Norbi)", "2. játékos (Anna)"), turns(output));
    }

    private List<String> turns(String output) {
        return java.util.regex.Pattern.compile("[12]\\. játékos \\([^)]*\\)")
                .matcher(output).results().map(result -> result.group()).toList();
    }
}
