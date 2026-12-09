package pap.norbert.beadando.rushhour.game;

import java.io.PrintStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pap.norbert.beadando.rushhour.command.Command;
import pap.norbert.beadando.rushhour.command.CommandParser;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.SavedGame;
import pap.norbert.beadando.rushhour.ui.BoardPrinter;

public final class GameEngine implements Game {
    private static final Logger LOGGER = LoggerFactory.getLogger(GameEngine.class);

    private final Scanner scanner;
    private final PrintStream output;
    private final CommandParser parser;
    private final BoardPrinter printer;
    private GameState state;
    private final List<Player> players;
    private final GameMode mode;
    private final ComputerPlayer computer;

    public GameEngine(Board board, List<Player> players, Scanner scanner, PrintStream output) {
        this(board, players, scanner, output, GameMode.HUMAN_VS_HUMAN);
    }

    public GameEngine(Board board, List<Player> players, Scanner scanner, PrintStream output, GameMode mode) {
        this(board, players, scanner, output, mode, new RandomComputerPlayer());
    }

    GameEngine(Board board, List<Player> players, Scanner scanner, PrintStream output,
            GameMode mode, ComputerPlayer computer) {
        this(new SavedGame(new GameState(board), players, mode), scanner, output, computer);
    }

    public GameEngine(SavedGame game, Scanner scanner, PrintStream output) {
        this(game, scanner, output, new RandomComputerPlayer());
    }

    private GameEngine(SavedGame game, Scanner scanner, PrintStream output, ComputerPlayer computer) {
        this.players = game.players();
        this.state = game.state();
        this.mode = game.mode();
        this.printer = new BoardPrinter(state.board());
        this.parser = new CommandParser(players, mode);
        this.scanner = scanner;
        this.output = output;
        this.computer = computer;
    }

    @Override
    public Optional<Player> start() {
        LOGGER.info("Játékmód: {}", mode);
        LOGGER.info("Játék indult: A={}, B={}, pálya={}x{}, járművek={}", players.get(0).name(),
                players.get(1).name(), state.board().getRows(), state.board().getColumns(),
                state.board().getVehicles().size());
        output.println(players.get(0).name() + ": A autó, kijárat jobbra.");
        output.println(players.get(1).name() + ": B autó, kijárat balra.");
        printer.print(state.board(), output);
        while (true) {
            if (mode == GameMode.HUMAN_VS_COMPUTER && state.currentPlayerIndex() == 1) {
                var selected = computer.chooseMove(state);
                if (selected.isEmpty()) {
                    output.println("A gépnek nincs szabályos lépése, kimarad.");
                    LOGGER.info("A gép kimarad: nincs szabályos lépés.");
                    state = state.passTurn();
                    continue;
                }
                var move = selected.get();
                state = move.execute(state);
                String description = move.vehicleId() + " " + directionKey(move.direction()) + " " + move.distance();
                output.println("Gép lépése: " + description);
                LOGGER.info("Gépi lépés: {}", description);
                printer.print(state.board(), output);
                if (state.isFinished()) {
                    return winner();
                }
                continue;
            }
            output.print((state.currentPlayerIndex() + 1) + ". játékos ("
                    + players.get(state.currentPlayerIndex()).name() + "), parancs: ");
            if (!scanner.hasNextLine()) {
                output.println("A bemenet véget ért, a program leáll.");
                LOGGER.info("Játék megszakadt: a bemenet véget ért.");
                return Optional.empty();
            }
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("exit")) {
                output.println("Kilépés.");
                LOGGER.info("Játék megszakítva az exit paranccsal.");
                return Optional.empty();
            }
            try {
                Command command = parser.parse(input);
                int playerIndex = state.currentPlayerIndex();
                state = command.execute(state);
                if (command.message().isEmpty()) {
                    LOGGER.info("Elfogadott lépés: játékos={}, parancs={}", playerIndex + 1, input);
                } else {
                    output.println(command.message());
                    LOGGER.info("Parancs végrehajtva: játékos={}, parancs={}", playerIndex + 1, input);
                }
                printer.print(state.board(), output);
                if (state.isFinished()) {
                    return winner();
                }
            } catch (IllegalArgumentException exception) {
                output.println("Érvénytelen lépés: " + exception.getMessage());
                LOGGER.warn("Elutasított lépés: játékos={}, parancs={}, ok={}",
                        state.currentPlayerIndex() + 1, input, exception.getMessage());
            } catch (IOException exception) {
                output.println("A mentés nem sikerült: " + exception.getMessage());
                LOGGER.error("Sikertelen mentés: {}", input, exception);
            }
        }
    }

    private Optional<Player> winner() {
        Player winner = players.get(state.winnerIndex());
        output.println("Győztes: " + winner.name() + "!");
        LOGGER.info("Játék vége. Győztes: {}", winner.name());
        return Optional.of(winner);
    }

    private String directionKey(Direction direction) {
        return switch (direction) {
            case UP -> "W";
            case DOWN -> "S";
            case LEFT -> "A";
            case RIGHT -> "D";
        };
    }
}
