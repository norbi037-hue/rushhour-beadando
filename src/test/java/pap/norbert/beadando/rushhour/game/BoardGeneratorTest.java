package pap.norbert.beadando.rushhour.game;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Vehicle;
import pap.norbert.beadando.rushhour.model.Position;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardGeneratorTest {
    @ParameterizedTest
    @CsvSource({"6,12", "9,17", "6,40", "20,12"})
    void generatedBoardsHaveLegalRoutesToBothExits(int rows, int columns) {
        for (int seed = 0; seed < 40; seed++) {
            var generated = new BoardGenerator(new Random(seed)).generateWithSolution(rows, columns);
            Board board = generated.board();
            assertEquals(rows, board.getRows());
            assertEquals(columns, board.getColumns());
            assertTrue(board.getVehicles().size() >= 6);
            assertAtLeastThreeBlockers(board, "A", true);
            assertAtLeastThreeBlockers(board, "B", false);
            Set<String> ids = new HashSet<>();
            for (Vehicle vehicle : board.getVehicles()) {
                assertTrue(ids.add(vehicle.id()));
                assertTrue(board.fits(vehicle));
                assertTrue(vehicle.length() == 2 || vehicle.length() == 3);
                for (Vehicle other : board.getVehicles()) {
                    if (!vehicle.id().equals(other.id())) {
                        assertFalse(vehicle.overlaps(other));
                    }
                }
            }

            GameState restored = new GameState(board);
            for (var step : generated.solutionToExits()) {
                restored = restored.move(step.vehicleId(), step.direction(), step.distance());
                assertFalse(restored.isFinished());
            }
            GameState aRoute = restored;
            if (aRoute.currentPlayerIndex() != 0) {
                aRoute = aRoute.move("B", Direction.RIGHT, 1);
            }
            assertEquals(0, aRoute.move("A", Direction.RIGHT, 2).winnerIndex());

            GameState bRoute = restored;
            if (bRoute.currentPlayerIndex() != 1) {
                bRoute = bRoute.move("A", Direction.LEFT, 1);
            }
            assertEquals(1, bRoute.move("B", Direction.LEFT, 2).winnerIndex());
        }
    }

    private int assertAtLeastThreeBlockers(Board board, String heroId, boolean right) {
        Vehicle hero = board.getVehicles().stream().filter(vehicle -> vehicle.id().equals(heroId))
                .findFirst().orElseThrow();
        Set<String> blockers = new HashSet<>();
        int first = right ? hero.position().column() + hero.length() : 0;
        int end = right ? board.getColumns() : hero.position().column();
        for (int column = first; column < end; column++) {
            Position cell = new Position(hero.position().row(), column);
            for (Vehicle vehicle : board.getVehicles()) {
                if (vehicle.occupies(cell)) {
                    blockers.add(vehicle.id());
                }
            }
        }
        assertTrue(blockers.size() >= 3, heroId + " kijárata előtt csak " + blockers.size() + " akadály van.");
        return blockers.size();
    }

    @Test
    void changesLayoutsAndVehicleCountsBetweenGenerations() {
        BoardGenerator generator = new BoardGenerator(new Random(24));
        Set<Integer> counts = new HashSet<>();
        Set<String> layouts = new HashSet<>();
        Set<Integer> blockerCounts = new HashSet<>();
        for (int index = 0; index < 30; index++) {
            Board board = generator.generate(6, 12);
            counts.add(board.getVehicles().size());
            layouts.add(board.getVehicles().toString());
            blockerCounts.add(assertAtLeastThreeBlockers(board, "A", true));
            blockerCounts.add(assertAtLeastThreeBlockers(board, "B", false));
        }
        assertTrue(counts.size() > 1);
        assertTrue(layouts.size() > 1);
        assertTrue(blockerCounts.stream().anyMatch(count -> count > 3));
    }

    @ParameterizedTest
    @CsvSource({"5,12", "6,11", "0,12", "6,0", "-1,12"})
    void rejectsDimensionsBelowMinimum(int rows, int columns) {
        assertThrows(IllegalArgumentException.class, () -> new BoardGenerator().generate(rows, columns));
    }
}
