package pap.norbert.beadando.rushhour.game;

import java.util.Optional;
import pap.norbert.beadando.rushhour.command.MoveCommand;
import pap.norbert.beadando.rushhour.model.GameState;

public interface ComputerPlayer {
    Optional<MoveCommand> chooseMove(GameState state);
}
