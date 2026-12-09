package pap.norbert.beadando.rushhour.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardMovementTest {

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 1})
    void rejectsVehiclesShorterThanTwoCells(int length) {
        assertThrows(IllegalArgumentException.class,
                () -> new Vehicle("C", new Position(0, 0), length, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class,
                () -> new Vehicle("C", new Position(0, 0), length, Orientation.VERTICAL));
    }

    @Test
    void identifiersIgnoreCaseForCreationMovementAndRemoval() {
        Board board = new Board(6, 12).withVehicle(
                new Vehicle("c", new Position(0, 0), 2, Orientation.HORIZONTAL));
        assertEquals("C", board.getVehicles().getFirst().id());
        Board moved = board.move("c", Direction.RIGHT, 1);
        assertEquals(new Position(0, 1), moved.getVehicles().getFirst().position());
        assertTrue(moved.withoutVehicle("c").getVehicles().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> board.withVehicle(
                new Vehicle("C", new Position(2, 0), 2, Orientation.HORIZONTAL)));
    }

    @ParameterizedTest
    @CsvSource({"HORIZONTAL,RIGHT,2,2,2,4", "HORIZONTAL,LEFT,2,2,2,0",
            "VERTICAL,DOWN,2,2,4,2", "VERTICAL,UP,2,2,0,2"})
    void movesAlongBothAxesWithoutChangingOriginal(Orientation orientation, Direction direction,
            int row, int column, int targetRow, int targetColumn) {
        Vehicle car = new Vehicle("A", new Position(row, column), 2, orientation);
        Board original = new Board(6, 6).withVehicle(car);
        Board moved = original.move("A", direction, 2);
        assertEquals(new Position(targetRow, targetColumn), moved.getVehicles().getFirst().position());
        assertEquals(car, original.getVehicles().getFirst());
        assertEquals(2, moved.getVehicles().getFirst().length());
        assertEquals(orientation, moved.getVehicles().getFirst().orientation());
    }

    @ParameterizedTest
    @CsvSource({"HORIZONTAL,RIGHT,1,0,0,3,VERTICAL", "HORIZONTAL,LEFT,1,6,0,4,VERTICAL",
            "VERTICAL,DOWN,0,1,3,0,HORIZONTAL", "VERTICAL,UP,6,1,4,0,HORIZONTAL",
            "HORIZONTAL,RIGHT,1,0,1,3,HORIZONTAL", "VERTICAL,DOWN,0,1,3,1,VERTICAL"})
    void cannotJumpOverBlockerEvenWhenDestinationIsFree(Orientation orientation,
            Direction direction, int row, int column, int blockerRow, int blockerColumn,
            Orientation blockerOrientation) {
        Board board = new Board(10, 10)
                .withVehicle(new Vehicle("A", new Position(row, column), 2, orientation))
                .withVehicle(new Vehicle("B", new Position(blockerRow, blockerColumn), 2,
                        blockerOrientation));
        assertThrows(IllegalArgumentException.class, () -> board.move("A", direction, 5));
        assertEquals(new Position(row, column), board.getVehicles().getFirst().position());
    }

    @ParameterizedTest
    @CsvSource({"LEFT,1", "RIGHT,5", "RIGHT,2147483647", "RIGHT,0", "RIGHT,-1",
            "RIGHT,-2147483648", "UP,1", "DOWN,1"})
    void rejectsInvalidHorizontalMoves(Direction direction, int distance) {
        Board board = new Board(4, 6).withVehicle(
                new Vehicle("A", new Position(0, 0), 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> board.move("A", direction, distance));
    }

    @Test
    void rejectsMissingVehicle() {
        Board board = new Board(6, 12);
        assertThrows(IllegalArgumentException.class, () -> board.move("missing", Direction.RIGHT, 1));
    }

    @Test
    void permitsAdjacentVehicleOutsideTravelPathAndPreservesOrder() {
        Vehicle first = new Vehicle("C", new Position(0, 0), 2, Orientation.VERTICAL);
        Vehicle car = new Vehicle("A", new Position(2, 1), 2, Orientation.HORIZONTAL);
        Vehicle last = new Vehicle("B", new Position(2, 5), 2, Orientation.VERTICAL);
        Board moved = new Board(6, 8).withVehicle(first).withVehicle(car).withVehicle(last)
                .move("A", Direction.RIGHT, 2);
        assertEquals(first, moved.getVehicles().get(0));
        assertEquals(new Position(2, 3), moved.getVehicles().get(1).position());
        assertEquals(last, moved.getVehicles().get(2));
    }

    @Test
    void handlesLargestBoardDimensionWithoutIntegerOverflow() {
        Board board = new Board(1, Integer.MAX_VALUE).withVehicle(
                new Vehicle("A", new Position(0, Integer.MAX_VALUE - 2), 2,
                        Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class, () -> board.move("A", Direction.RIGHT, 10));
        Board moved = board.move("A", Direction.LEFT, Integer.MAX_VALUE - 2);
        assertEquals(new Position(0, 0), moved.getVehicles().getFirst().position());
    }
}
