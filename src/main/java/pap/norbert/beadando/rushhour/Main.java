package pap.norbert.beadando.rushhour;

import java.nio.file.Path;
import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pap.norbert.beadando.rushhour.repository.JdbcScoreRepository;
import pap.norbert.beadando.rushhour.repository.ScoreStorageException;
import pap.norbert.beadando.rushhour.ui.ConsoleApplication;

public final class Main {
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        System.out.println("Rush Hour");
        System.out.println("Programozási technológiák beadandó");

        LOGGER.info("Az alkalmazás elindult.");
        try (Scanner scanner = new Scanner(System.in)) {
            Path file = Path.of(System.getProperty("rushhour.dataDir", "data"), "scores.db");
            var scores = new JdbcScoreRepository(file);
            new ConsoleApplication(scanner, System.out, scores).run();
        } catch (ScoreStorageException exception) {
            System.out.println(exception.getMessage() + " Részletek a naplóban.");
        } finally {
            LOGGER.info("Az alkalmazás leállt.");
        }
    }
}
