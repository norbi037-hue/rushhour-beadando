package pap.norbert.beadando.rushhour.command;

import java.io.IOException;
import java.nio.file.Path;
import pap.norbert.beadando.rushhour.io.BoardWriter;
import pap.norbert.beadando.rushhour.model.GameState;

public record SaveCommand(Path path) implements Command {
    @Override
    public GameState execute(GameState state) throws IOException {
        new BoardWriter().save(state.board(), path);
        return state;
    }

    @Override
    public String message() {
        return "Pálya elmentve: " + path;
    }
}
