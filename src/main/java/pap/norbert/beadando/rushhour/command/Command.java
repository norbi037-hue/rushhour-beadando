package pap.norbert.beadando.rushhour.command;

import java.io.IOException;
import pap.norbert.beadando.rushhour.model.GameState;

public interface Command {
    GameState execute(GameState state) throws IOException;

    default String message() {
        return "";
    }
}
