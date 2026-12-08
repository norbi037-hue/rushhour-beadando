package pap.norbert.beadando.rushhour.game;

import java.util.Optional;
import pap.norbert.beadando.rushhour.model.Player;

public interface Game {
    Optional<Player> start();
}
