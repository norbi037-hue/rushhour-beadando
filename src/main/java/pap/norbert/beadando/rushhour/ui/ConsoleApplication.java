package pap.norbert.beadando.rushhour.ui;

import java.io.PrintStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.NoSuchElementException;
import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pap.norbert.beadando.rushhour.game.GameEngine;
import pap.norbert.beadando.rushhour.game.Game;
import pap.norbert.beadando.rushhour.game.BoardGenerator;
import pap.norbert.beadando.rushhour.io.GameFileStore;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.repository.ScoreRepository;
import pap.norbert.beadando.rushhour.repository.ScoreStorageException;

public final class ConsoleApplication {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConsoleApplication.class);
    private final Scanner scanner;
    private final PrintStream output;
    private final ScoreRepository scores;

    public ConsoleApplication(Scanner scanner, PrintStream output, ScoreRepository scores) {
        this.scanner = scanner;
        this.output = output;
        this.scores = scores;
    }

    public void run() {
        try {
            while (true) {
                output.println("1 - Új játék\n2 - Eredménytábla\n3 - Mérkőzés folytatása\n0 - Kilépés");
                output.print("Választás: ");
                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1" -> play();
                    case "2" -> showScores();
                    case "3" -> resumeGame();
                    case "0" -> {
                        return;
                    }
                    default -> output.println("Kérlek, 0-t, 1-et, 2-t vagy 3-at adj meg!");
                }
            }
        } catch (NoSuchElementException exception) {
            output.println("A bemenet véget ért, a program leáll.");
            LOGGER.info("A konzol bemenete véget ért.");
        }
    }

    private void play() {
        PlayerSetup playerSetup = new PlayerSetup(scanner, output);
        var mode = playerSetup.readMode();
        BoardSetup setup = new BoardSetup(scanner, output);
        Board board;
        while (true) {
            board = setup.readBoard();
            try {
                new GameState(board);
                break;
            } catch (IllegalArgumentException exception) {
                output.println("A pálya nem használható: " + exception.getMessage());
                LOGGER.warn("Elutasított pálya: {}", exception.getMessage());
            }
        }
        output.println("Táblaméret: " + board.getRows() + " sor, " + board.getColumns() + " oszlop");
        output.println("A táblán lévő járművek száma: " + board.getVehicles().size());
        var players = playerSetup.readPlayers(mode);
        Game game = new GameEngine(board, players, scanner, output, mode);
        game.start().ifPresent(this::saveWin);
    }

    private void saveWin(Player winner) {
        try {
            scores.recordWin(winner);
            output.println("A győzelem bekerült az eredménytáblába.");
        } catch (ScoreStorageException exception) {
            output.println("A győzelmet nem sikerült elmenteni. Részletek a naplóban.");
        }
    }

    private void resumeGame() {
        output.print("A mérkőzésfájl elérési útja (Enter: data/game.xml): ");
        String path = scanner.nextLine().trim();
        try {
            var saved = new GameFileStore().load(Path.of(path.isEmpty() ? "data/game.xml" : path));
            if (saved.state().board().getRows() < BoardGenerator.MIN_ROWS
                    || saved.state().board().getColumns() < BoardGenerator.MIN_COLUMNS) {
                throw new IllegalArgumentException("A pálya mérete legalább 6×12 legyen.");
            }
            LOGGER.info("Mérkőzés betöltve: {}", path);
            Game game = new GameEngine(saved, scanner, output);
            game.start().ifPresent(this::saveWin);
        } catch (IOException | IllegalArgumentException exception) {
            output.println("A mérkőzés nem tölthető be: " + exception.getMessage());
            LOGGER.warn("Sikertelen mérkőzésbetöltés: {}", path, exception);
        }
    }

    private void showScores() {
        try {
            var results = scores.findAll();
            output.println("Eredménytábla — győzelmek");
            if (results.isEmpty()) {
                output.println("Még nincs elmentett győzelem.");
            }
            for (int index = 0; index < results.size(); index++) {
                var score = results.get(index);
                output.println((index + 1) + ". " + score.playerName() + " — " + score.wins());
            }
        } catch (ScoreStorageException exception) {
            output.println("Az eredménytábla nem olvasható. Részletek a naplóban.");
        }
    }
}
