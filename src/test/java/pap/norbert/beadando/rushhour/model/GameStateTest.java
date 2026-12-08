package pap.norbert.beadando.rushhour.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStateTest {
    @Test
    void passingTurnKeepsBoardAndCannotContinueFinishedGame() {
        GameState state = new GameState(board());
        GameState next = state.passTurn();
        assertEquals(1, next.currentPlayerIndex());
        assertEquals(state.board(), next.board());
        assertEquals(0, next.passTurn().currentPlayerIndex());
        GameState finished = state.move("A", Direction.RIGHT, 100);
        assertThrows(IllegalArgumentException.class, finished::passTurn);
    }
    private Board board() {
        return new Board(4, 8)
                .withVehicle(new Vehicle("A", new Position(1, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(2, 6), 2, Orientation.HORIZONTAL));
    }

    @Test
    void edgeIsNotAWinAndNormalMoveChangesTurn() {
        GameState original = new GameState(board());
        GameState moved = original.move("A", Direction.RIGHT, 6);
        assertFalse(moved.isFinished());
        assertEquals(1, moved.currentPlayerIndex());
        assertEquals(new Position(1, 6), moved.board().getVehicles().getFirst().position());
        assertEquals(0, original.currentPlayerIndex());
        assertEquals(new Position(1, 0), original.board().getVehicles().getFirst().position());
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 8, 9, 20, 100, Integer.MAX_VALUE})
    void firstPlayerCanExitAndWinnerCarIsRemoved(int distance) {
        GameState won = new GameState(board()).move("A", Direction.RIGHT, distance);
        assertTrue(won.isFinished());
        assertEquals(0, won.winnerIndex());
        assertEquals(0, won.currentPlayerIndex());
        assertEquals(1, won.board().getVehicles().size());
        assertEquals("B", won.board().getVehicles().getFirst().id());
        assertThrows(IllegalArgumentException.class, () -> won.move("B", Direction.LEFT, 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 8, 9, 20, 100, Integer.MAX_VALUE})
    void secondPlayerCanExitLeft(int distance) {
        GameState state = new GameState(board()).move("A", Direction.RIGHT, 1);
        GameState won = state.move("B", Direction.LEFT, distance);
        assertEquals(1, won.winnerIndex());
        assertEquals("A", won.board().getVehicles().getFirst().id());
    }

    @Test
    void canExitFromEdgeOnLaterTurn() {
        GameState state = new GameState(board()).move("A", Direction.RIGHT, 6)
                .move("B", Direction.LEFT, 1);
        assertTrue(state.move("A", Direction.RIGHT, 1).isFinished());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsInvalidDistances(int distance) {
        GameState state = new GameState(board());
        assertThrows(IllegalArgumentException.class, () -> state.move("A", Direction.RIGHT, distance));
        assertFalse(state.isFinished());
        assertEquals(0, state.currentPlayerIndex());
    }

    @ParameterizedTest
    @ValueSource(ints = {8, 20, Integer.MAX_VALUE})
    void cannotExitThroughBlockerEvenIfExitCellIsEmpty(int distance) {
        Board blocked = board().withVehicle(new Vehicle("C", new Position(0, 4), 3,
                Orientation.VERTICAL));
        GameState state = new GameState(blocked);
        assertThrows(IllegalArgumentException.class, () -> state.move("A", Direction.RIGHT, distance));
        assertFalse(state.isFinished());
        assertEquals(3, state.board().getVehicles().size());
    }

    @Test
    void cannotExitOpponentsCar() {
        GameState state = new GameState(board());
        assertThrows(IllegalArgumentException.class, () -> state.move("B", Direction.LEFT, 8));
        assertEquals(0, state.currentPlayerIndex());
    }

    @Test
    void bothPlayersMayMoveSharedBlockers() {
        Board board = board().withVehicle(new Vehicle("C", new Position(0, 0), 2,
                Orientation.HORIZONTAL));
        GameState firstMove = new GameState(board).move("c", Direction.RIGHT, 1);
        GameState secondMove = firstMove.move("C", Direction.LEFT, 1);
        assertEquals(1, firstMove.currentPlayerIndex());
        assertEquals(0, secondMove.currentPlayerIndex());
        assertEquals(board.getVehicles(), secondMove.board().getVehicles());
    }

    @ParameterizedTest
    @ValueSource(strings = {"B", "b"})
    void firstPlayerCannotMoveSecondPlayersHero(String id) {
        GameState state = new GameState(board());
        assertThrows(IllegalArgumentException.class, () -> state.move(id, Direction.LEFT, 1));
        assertEquals(0, state.currentPlayerIndex());
        assertEquals(board().getVehicles(), state.board().getVehicles());
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "a"})
    void secondPlayerCannotMoveFirstPlayersHero(String id) {
        GameState state = new GameState(board()).move("A", Direction.RIGHT, 1);
        assertThrows(IllegalArgumentException.class, () -> state.move(id, Direction.LEFT, 1));
        assertEquals(1, state.currentPlayerIndex());
        assertEquals(new Position(1, 1), state.board().getVehicles().getFirst().position());
    }

    @Test
    void ordinaryVehiclesAndWrongEdgesCannotExit() {
        Board board = board().withVehicle(new Vehicle("C", new Position(0, 0), 2,
                Orientation.HORIZONTAL));
        GameState state = new GameState(board);
        assertThrows(IllegalArgumentException.class, () -> state.move("C", Direction.RIGHT, 8));
        assertThrows(IllegalArgumentException.class, () -> state.move("A", Direction.LEFT, 2));
        assertThrows(IllegalArgumentException.class, () -> state.move("A", Direction.DOWN, 4));
    }

    @Test
    void validatesBothHeroesAndTheirOrientation() {
        assertThrows(IllegalArgumentException.class, () -> new GameState(new Board(4, 8)));
        Board missingB = new Board(4, 8).withVehicle(
                new Vehicle("A", new Position(0, 0), 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> new GameState(missingB));
        Board verticalB = missingB.withVehicle(
                new Vehicle("B", new Position(0, 4), 2, Orientation.VERTICAL));
        assertThrows(IllegalArgumentException.class, () -> new GameState(verticalB));
    }
}
