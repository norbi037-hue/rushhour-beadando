package pap.norbert.beadando.rushhour.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class BoardEqualityTest {
    @Test
    void equalPositionsHaveEqualHashesRegardlessOfInsertionOrder() {
        Vehicle a = new Vehicle("A", new Position(0, 0), 2, Orientation.HORIZONTAL);
        Vehicle b = new Vehicle("B", new Position(2, 0), 2, Orientation.HORIZONTAL);
        Board first = new Board(6, 12).withVehicle(a).withVehicle(b);
        Board second = new Board(6, 12).withVehicle(b).withVehicle(a);
        assertEquals(first, first);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, first.move("A", Direction.RIGHT, 1));
        assertNotEquals(first, new Board(7, 12).withVehicle(a).withVehicle(b));
        assertNotEquals(first, new Board(6, 13).withVehicle(a).withVehicle(b));
        assertNotEquals(first, null);
        assertNotEquals(first, "board");
    }
}
