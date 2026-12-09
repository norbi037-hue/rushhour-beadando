package pap.norbert.beadando.rushhour.model;

import java.util.List;
import java.util.Objects;

public record SavedGame(GameState state, List<Player> players, GameMode mode) {
    public SavedGame {
        Objects.requireNonNull(state, "A játékállapotot meg kell adni.");
        Objects.requireNonNull(mode, "A játékmódot meg kell adni.");
        players = List.copyOf(players);
        if (players.size() != 2) {
            throw new IllegalArgumentException("Pontosan két játékos szükséges.");
        }
        if (state.isFinished()) {
            throw new IllegalArgumentException("Befejezett mérkőzést nem lehet folytatásra menteni.");
        }
    }
}
