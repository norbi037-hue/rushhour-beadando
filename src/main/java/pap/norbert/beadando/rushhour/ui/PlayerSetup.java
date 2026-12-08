package pap.norbert.beadando.rushhour.ui;

import java.io.PrintStream;
import java.util.List;
import java.util.Scanner;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.GameMode;

public final class PlayerSetup {
    private final Scanner scanner;
    private final PrintStream output;

    public PlayerSetup(Scanner scanner, PrintStream output) {
        this.scanner = scanner;
        this.output = output;
    }

    public List<Player> readPlayers() {
        return readPlayers(GameMode.HUMAN_VS_HUMAN);
    }

    public GameMode readMode() {
        while (true) {
            output.println("1 - Ember ellen\n2 - Gép ellen");
            output.print("Játékmód: ");
            String choice = scanner.nextLine().trim();
            if (choice.equals("1")) {
                return GameMode.HUMAN_VS_HUMAN;
            }
            if (choice.equals("2")) {
                return GameMode.HUMAN_VS_COMPUTER;
            }
            output.println("Kérlek, 1-et vagy 2-t adj meg!");
        }
    }

    public List<Player> readPlayers(GameMode mode) {
        Player first = readPlayer(1);
        Player second = mode == GameMode.HUMAN_VS_COMPUTER ? new Player("Gép") : readPlayer(2);
        return List.of(first, second);
    }

    private Player readPlayer(int number) {
        while (true) {
            output.print(number + ". játékos neve: ");
            String name = scanner.nextLine();
            if (!name.isBlank()) {
                return new Player(name);
            }
            output.println("A játékos neve nem lehet üres.");
        }
    }
}
