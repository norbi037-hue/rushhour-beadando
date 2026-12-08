package pap.norbert.beadando.rushhour.game;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pap.norbert.beadando.rushhour.command.MoveCommand;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ComputerGameTest {
    @TempDir
    Path directory;
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    private final List<Player> players = List.of(new Player("Norbi"), new Player("Gép"));

    private Board board() {
        return new Board(6, 12)
                .withVehicle(new Vehicle("A", new Position(2, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(3, 10), 2, Orientation.HORIZONTAL));
    }

    private Optional<Player> run(Board board, String input, ComputerPlayer computer) {
        try (Scanner scanner = new Scanner(input);
                PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            return new GameEngine(board, players, scanner, output,
                    GameMode.HUMAN_VS_COMPUTER, computer).start();
        }
    }

    @Test
    void computerPlaysAndWinsWithoutReadingAnotherInputLine() {
        var result = run(board(), "a d 1\n", new RandomComputerPlayer());
        assertEquals(Optional.of(new Player("Gép")), result);
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("Gép lépése: B A 11"));
    }

    @Test
    void invalidInputAndSaveDoNotTriggerComputerTurn() {
        ComputerPlayer computer = mock(ComputerPlayer.class);
        run(board(), "a w 1\nsave " + directory.resolve("board.txt") + "\nexit\n", computer);
        verifyNoInteractions(computer);
    }

    @Test
    void humanWinningMoveEndsBeforeComputerTurn() {
        ComputerPlayer computer = mock(ComputerPlayer.class);
        assertEquals(Optional.of(new Player("Norbi")), run(board(), "a d 100\n", computer));
        verifyNoInteractions(computer);
    }

    @Test
    void computerWithNoLegalMovePassesAndHumanCanContinue() {
        Board board = new Board(2, 12)
                .withVehicle(new Vehicle("A", new Position(0, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(1, 10), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("C", new Position(1, 0), 10, Orientation.HORIZONTAL));
        assertTrue(run(board, "a d 1\nexit\n", new RandomComputerPlayer()).isEmpty());
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("A gépnek nincs szabályos lépése"));
    }

    @Test
    void computerCanMoveSharedObstaclesAndUsesAllDirectionLabels() {
        Board board = board()
                .withVehicle(new Vehicle("C", new Position(1, 5), 3, Orientation.VERTICAL))
                .withVehicle(new Vehicle("D", new Position(5, 4), 2, Orientation.HORIZONTAL));
        var moves = new ArrayDeque<>(List.of(new MoveCommand("C", Direction.UP, 1),
                new MoveCommand("C", Direction.DOWN, 1), new MoveCommand("D", Direction.RIGHT, 1),
                new MoveCommand("D", Direction.LEFT, 1)));
        run(board, "a d 1\na a 1\na d 1\na a 1\nexit\n", state -> Optional.of(moves.remove()));
        String text = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Gép lépése: C W 1"));
        assertTrue(text.contains("Gép lépése: C S 1"));
        assertTrue(text.contains("Gép lépése: D D 1"));
        assertTrue(text.contains("Gép lépése: D A 1"));
        assertTrue(moves.isEmpty());
    }
}
