package pap.norbert.beadando.rushhour.game;

import java.time.Duration;
import java.util.HashSet;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomComputerPlayerTest {
    private Board board(boolean blocked) {
        Board board = new Board(6, 12)
                .withVehicle(new Vehicle("A", new Position(2, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(3, 10), 2, Orientation.HORIZONTAL));
        if (blocked) {
            board = board.withVehicle(new Vehicle("C", new Position(1, 5), 3, Orientation.VERTICAL))
                    .withVehicle(new Vehicle("D", new Position(5, 4), 2, Orientation.HORIZONTAL));
        }
        return board;
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void randomMovesAreLegalAndNeverUseOpponentsHero(int playerIndex) {
        GameState initial = new GameState(board(true));
        GameState state = playerIndex == 0 ? initial : initial.move("A", Direction.RIGHT, 1);
        var directions = new HashSet<Direction>();
        var moves = new HashSet<String>();
        var computer = new RandomComputerPlayer(new Random(24 + playerIndex));
        for (int seed = 0; seed < 100; seed++) {
            var selected = computer.chooseMove(state);
            assertTrue(selected.isPresent());
            var move = selected.orElseThrow();
            assertNotEquals(playerIndex == 0 ? "B" : "A", move.vehicleId());
            GameState changed = move.execute(state);
            assertEquals(1 - playerIndex, changed.currentPlayerIndex());
            assertFalse(changed.isFinished());
            directions.add(move.direction());
            moves.add(move.toString());
        }
        assertEquals(4, directions.size());
        assertTrue(moves.size() > 1);
        assertEquals(board(true), initial.board());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void takesImmediateWinningMoveWhenExitIsClear(int playerIndex) {
        GameState initial = new GameState(board(false));
        GameState state = playerIndex == 0 ? initial : initial.move("A", Direction.RIGHT, 1);
        var move = new RandomComputerPlayer().chooseMove(state).orElseThrow();
        assertEquals(playerIndex == 0 ? "A" : "B", move.vehicleId());
        assertEquals(playerIndex, move.execute(state).winnerIndex());
    }

    @Test
    void noLegalMoveIsDetectedWithoutRetryLoop() {
        Board board = new Board(2, 4)
                .withVehicle(new Vehicle("A", new Position(0, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(1, 2), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("C", new Position(0, 2), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("D", new Position(1, 0), 2, Orientation.HORIZONTAL));
        GameState state = new GameState(board);
        var computer = new RandomComputerPlayer();
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertTrue(computer.chooseMove(state).isEmpty());
            assertTrue(computer.chooseMove(state.passTurn()).isEmpty());
        });
    }

    @Test
    void finishedGameHasNoFurtherComputerMove() {
        GameState finished = new GameState(board(false)).move("A", Direction.RIGHT, 100);
        assertTrue(new RandomComputerPlayer().chooseMove(finished).isEmpty());
    }

    @Test
    void largeBoardDoesNotEnumerateEveryPossibleDistance() {
        Board board = new Board(6, Integer.MAX_VALUE)
                .withVehicle(new Vehicle("A", new Position(2, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(3, Integer.MAX_VALUE - 2),
                        2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("C", new Position(1, Integer.MAX_VALUE / 2),
                        3, Orientation.VERTICAL));
        GameState state = new GameState(board);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            var move = new RandomComputerPlayer(new Random(24)).chooseMove(state).orElseThrow();
            assertFalse(move.execute(state).isFinished());
        });
    }
}
