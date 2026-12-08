package pap.norbert.beadando.rushhour.repository;

import java.util.List;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Score;

public interface ScoreRepository {
    void recordWin(Player player);
    List<Score> findAll();
}
