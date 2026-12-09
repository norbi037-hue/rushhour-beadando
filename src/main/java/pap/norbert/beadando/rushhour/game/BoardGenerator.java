package pap.norbert.beadando.rushhour.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.random.RandomGenerator;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;

public final class BoardGenerator {
    public static final int MIN_ROWS = 6;
    public static final int MIN_COLUMNS = 12;
    private final RandomGenerator random;

    public BoardGenerator() {
        this(new Random());
    }

    public BoardGenerator(RandomGenerator random) {
        this.random = Objects.requireNonNull(random);
    }

    public Board generate(int rows, int columns) {
        return generateWithSolution(rows, columns).board();
    }

    GeneratedBoard generateWithSolution(int rows, int columns) {
        if (rows < MIN_ROWS || columns < MIN_COLUMNS) {
            throw new IllegalArgumentException("A pálya mérete legalább 6 sor és 12 oszlop legyen.");
        }
        int upperRow = random.nextInt(rows - 1);
        int aRow = upperRow + random.nextInt(2);
        int bRow = upperRow + (aRow == upperRow ? 1 : 0);
        int parkedRow = upperRow >= 2 ? upperRow - 2 : upperRow + 2;
        Direction blockDirection = parkedRow < upperRow ? Direction.DOWN : Direction.UP;
        Direction clearDirection = parkedRow < upperRow ? Direction.UP : Direction.DOWN;
        Set<Integer> blockerColumns = new HashSet<>();
        int initialBlockers = random.nextInt(3, 6);
        while (blockerColumns.size() < initialBlockers) {
            blockerColumns.add(random.nextInt(2, columns - 2));
        }
        Board board = new Board(rows, columns)
                .withVehicle(new Vehicle("A", new Position(aRow, columns - 2), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(bRow, 0), 2, Orientation.HORIZONTAL));
        List<String> blockers = new ArrayList<>();
        for (int column : blockerColumns.stream().sorted().toList()) {
            String id = nextId(board);
            board = board.withVehicle(new Vehicle(id, new Position(parkedRow, column), 2,
                    Orientation.VERTICAL));
            blockers.add(id);
        }
        int extraRow = 0;
        while (extraRow == aRow || extraRow == bRow
                || extraRow == parkedRow || extraRow == parkedRow + 1) {
            extraRow++;
        }
        board = board.withVehicle(new Vehicle(nextId(board), new Position(extraRow, 0), 2,
                Orientation.HORIZONTAL));
        int maximum = (int) Math.min(26L, (long) rows * columns / 5);
        int targetCount = random.nextInt(6, maximum + 1);
        for (int attempt = 0; attempt < 2000 && board.getVehicles().size() < targetCount; attempt++) {
            Orientation orientation = random.nextBoolean() ? Orientation.HORIZONTAL : Orientation.VERTICAL;
            int length = random.nextInt(2, 4);
            Position position = new Position(random.nextInt(rows), random.nextInt(columns));
            Vehicle vehicle = new Vehicle(nextId(board), position, length, orientation);
            int lastRow = position.row() + (orientation == Orientation.VERTICAL ? length - 1 : 0);
            if ((position.row() <= aRow && aRow <= lastRow)
                    || (position.row() <= bRow && bRow <= lastRow)) {
                continue;
            }
            int lastColumn = position.column()
                    + (orientation == Orientation.HORIZONTAL ? length - 1 : 0);
            if (blockerColumns.stream().anyMatch(column -> position.column() <= column
                    && column <= lastColumn)) {
                continue;
            }
            try {
                board = board.withVehicle(vehicle);
            } catch (IllegalArgumentException exception) {
            }
        }

        List<Step> reverseMoves = new ArrayList<>();
        int aDistance = columns - 2;
        int bDistance = columns - 2;
        board = board.move("A", Direction.LEFT, aDistance);
        reverseMoves.add(new Step("A", Direction.RIGHT, aDistance));
        board = board.move("B", Direction.RIGHT, bDistance);
        reverseMoves.add(new Step("B", Direction.LEFT, bDistance));
        for (String id : blockers) {
            board = board.move(id, blockDirection, 2);
            reverseMoves.add(new Step(id, clearDirection, 2));
        }
        for (int attempt = 0, accepted = 0; attempt < 4000 && accepted < 120; attempt++) {
            Vehicle vehicle = board.getVehicles().get(random.nextInt(board.getVehicles().size()));
            int playerIndex = reverseMoves.size() % 2;
            if ((vehicle.id().equals("A") && playerIndex != 0)
                    || (vehicle.id().equals("B") && playerIndex != 1)) {
                continue;
            }
            boolean positive = random.nextBoolean();
            Direction direction = vehicle.orientation() == Orientation.HORIZONTAL
                    ? (positive ? Direction.RIGHT : Direction.LEFT)
                    : (positive ? Direction.DOWN : Direction.UP);
            Direction opposite = vehicle.orientation() == Orientation.HORIZONTAL
                    ? (positive ? Direction.LEFT : Direction.RIGHT)
                    : (positive ? Direction.UP : Direction.DOWN);
            int distance = random.nextInt(1, 4);
            try {
                Board candidate = board.move(vehicle.id(), direction, distance);
                if (blockerCount(candidate, "A", Direction.RIGHT) < 3
                        || blockerCount(candidate, "B", Direction.LEFT) < 3) {
                    continue;
                }
                board = candidate;
                reverseMoves.add(new Step(vehicle.id(), opposite, distance));
                accepted++;
            } catch (IllegalArgumentException exception) {
            }
        }
        if (reverseMoves.size() % 2 == 0) {
            Step last = reverseMoves.removeLast();
            board = board.move(last.vehicleId(), last.direction(), last.distance());
        }
        Collections.reverse(reverseMoves);
        return new GeneratedBoard(board, List.copyOf(reverseMoves));
    }

    private String nextId(Board board) {
        return Character.toString('A' + board.getVehicles().size());
    }

    private long blockerCount(Board board, String heroId, Direction direction) {
        Vehicle hero = board.getVehicles().stream().filter(vehicle -> vehicle.id().equals(heroId))
                .findFirst().orElseThrow();
        int start = direction == Direction.RIGHT ? hero.position().column() + hero.length() : 0;
        int length = direction == Direction.RIGHT ? board.getColumns() - start : hero.position().column();
        if (length == 0) {
            return 0;
        }
        return board.getVehicles().stream().filter(vehicle -> !vehicle.id().equals(heroId))
                .filter(vehicle -> vehicle.position().column() < start + length)
                .filter(vehicle -> vehicle.occupies(new Position(hero.position().row(),
                        Math.max(start, vehicle.position().column())))).count();
    }

    record Step(String vehicleId, Direction direction, int distance) { }

    record GeneratedBoard(Board board, List<Step> solutionToExits) { }
}
