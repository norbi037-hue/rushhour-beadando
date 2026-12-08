package pap.norbert.beadando.rushhour.command;

import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Direction;

public record MoveCommand(String vehicleId, Direction direction, int distance) implements Command {

    @Override
    public GameState execute(GameState state) {
        return state.move(vehicleId, direction, distance);
    }
}
