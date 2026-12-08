package pap.norbert.beadando.rushhour.game;

import java.util.ArrayList;
import java.util.Optional;
import java.util.Random;
import java.util.random.RandomGenerator;
import pap.norbert.beadando.rushhour.command.MoveCommand;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Vehicle;

public final class RandomComputerPlayer implements ComputerPlayer {
    private final RandomGenerator random;

    public RandomComputerPlayer() {
        this(new Random());
    }

    public RandomComputerPlayer(RandomGenerator random) {
        this.random = random;
    }

    @Override
    public Optional<MoveCommand> chooseMove(GameState state) {
        if (state.isFinished()) {
            return Optional.empty();
        }
        String heroId = state.currentPlayerIndex() == 0 ? "A" : "B";
        String opponentId = state.currentPlayerIndex() == 0 ? "B" : "A";
        var ranges = new ArrayList<MoveRange>();
        long total = 0;
        for (Vehicle vehicle : state.board().getVehicles()) {
            if (vehicle.id().equals(opponentId)) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                if (vehicle.orientation() != direction.orientation()) {
                    continue;
                }
                int maximum = maximumDistance(state, vehicle, direction, heroId);
                int legal = largestLegalDistance(state, vehicle.id(), direction, maximum);
                if (legal > 0) {
                    MoveCommand move = new MoveCommand(vehicle.id(), direction, legal);
                    if (move.execute(state).isFinished()) {
                        return Optional.of(move);
                    }
                    ranges.add(new MoveRange(vehicle.id(), direction, legal));
                    total += legal;
                }
            }
        }
        if (total == 0) {
            return Optional.empty();
        }
        long choice = random.nextLong(total);
        for (MoveRange range : ranges) {
            if (choice < range.maximum()) {
                return Optional.of(new MoveCommand(range.vehicleId(), range.direction(), (int) choice + 1));
            }
            choice -= range.maximum();
        }
        throw new IllegalStateException("Nem választható gépi lépés.");
    }

    private int maximumDistance(GameState state, Vehicle vehicle, Direction direction, String heroId) {
        int distance = switch (direction) {
            case UP -> vehicle.position().row();
            case DOWN -> state.board().getRows() - vehicle.position().row() - vehicle.length();
            case LEFT -> vehicle.position().column();
            case RIGHT -> state.board().getColumns() - vehicle.position().column() - vehicle.length();
        };
        boolean exit = vehicle.id().equals(heroId)
                && ((heroId.equals("A") && direction == Direction.RIGHT)
                || (heroId.equals("B") && direction == Direction.LEFT));
        return exit ? distance + 1 : distance;
    }

    private int largestLegalDistance(GameState state, String id, Direction direction, int maximum) {
        int low = 0;
        int high = maximum;
        while (low < high) {
            int middle = (int) (low + ((long) high - low + 1) / 2);
            try {
                state.move(id, direction, middle);
                low = middle;
            } catch (IllegalArgumentException exception) {
                high = middle - 1;
            }
        }
        return low;
    }

    private record MoveRange(String vehicleId, Direction direction, int maximum) { }
}
