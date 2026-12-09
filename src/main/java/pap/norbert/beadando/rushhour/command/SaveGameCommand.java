package pap.norbert.beadando.rushhour.command;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import pap.norbert.beadando.rushhour.io.GameFileStore;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.SavedGame;

public record SaveGameCommand(Path path, List<Player> players, GameMode mode) implements Command {
    public SaveGameCommand {
        Objects.requireNonNull(path, "A mentés helyét meg kell adni.");
        Objects.requireNonNull(mode, "A játékmódot meg kell adni.");
        players = List.copyOf(players);
        if (players.size() != 2) {
            throw new IllegalArgumentException("A mérkőzés mentéséhez két játékos szükséges.");
        }
    }

    @Override
    public GameState execute(GameState state) throws IOException {
        new GameFileStore().save(new SavedGame(state, players, mode), path);
        return state;
    }

    @Override
    public String message() {
        return "Mérkőzés elmentve: " + path;
    }
}
