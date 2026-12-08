package pap.norbert.beadando.rushhour.ui;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.file.NoSuchFileException;
import java.util.Scanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pap.norbert.beadando.rushhour.io.BoardLoader;
import pap.norbert.beadando.rushhour.game.BoardGenerator;
import pap.norbert.beadando.rushhour.model.Board;

public final class BoardSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger(BoardSetup.class);

    private final Scanner scanner;
    private final PrintStream output;
    private final BoardLoader loader = new BoardLoader();
    private final BoardGenerator generator = new BoardGenerator();

    public BoardSetup(Scanner scanner) {
        this(scanner, System.out);
    }

    public BoardSetup(Scanner scanner, PrintStream output) {
        this.scanner = scanner;
        this.output = output;
    }

    public Board readBoard() {
        while (true) {
            output.println("Milyen táblán szeretnél játszani?");
            output.println("1 - Véletlen 6×12-es pálya");
            output.println("2 - Véletlen pálya egyéni mérettel (legalább 6×12)");
            output.println("3 - Saját pályafájl betöltése");
            output.print("Választás (1, 2 vagy 3): ");

            String choice = scanner.nextLine().trim();
            if (choice.equals("1")) {
                return generator.generate(6, 12);
            }
            if (choice.equals("2")) {
                int rows = readIntegerAtLeast("Sorok száma (minimum 6): ", BoardGenerator.MIN_ROWS);
                int columns = readIntegerAtLeast("Oszlopok száma (minimum 12): ", BoardGenerator.MIN_COLUMNS);
                return generator.generate(rows, columns);
            }
            if (choice.equals("3")) {
                output.print("A pályafájl elérési útja: ");
                String path = scanner.nextLine().trim();
                if (path.isEmpty()) {
                    output.println("A fájl elérési útja nem lehet üres.");
                    continue;
                }
                try {
                    Board board = loader.load(Path.of(path));
                    LOGGER.info("Pályafájl beolvasva: {}, méret={}x{}", path,
                            board.getRows(), board.getColumns());
                    if (board.getRows() < BoardGenerator.MIN_ROWS
                            || board.getColumns() < BoardGenerator.MIN_COLUMNS) {
                        output.println("A pálya mérete legalább 6 sor és 12 oszlop legyen.");
                        continue;
                    }
                    return board;
                } catch (NoSuchFileException exception) {
                    output.println("A pályafájl nem található. Új 6×12-es pálya készült.");
                    LOGGER.warn("Hiányzó pályafájl: {}", path);
                    return generator.generate(6, 12);
                } catch (IOException | IllegalArgumentException exception) {
                    LOGGER.warn("Sikertelen pályabetöltés: {}", path, exception);
                    output.println("A betöltés sikertelen: " + exception.getMessage());
                    continue;
                }
            }

            output.println("Kérlek, 1-et, 2-t vagy 3-at adj meg!");
        }
    }

    private int readIntegerAtLeast(String question, int minimum) {
        while (true) {
            output.print(question);
            String input = scanner.nextLine().trim();

            try {
                int value = Integer.parseInt(input);
                if (value >= minimum) {
                    return value;
                }
            } catch (NumberFormatException exception) {
            }

            output.println("Kérlek, legalább " + minimum + " értékű egész számot adj meg!");
        }
    }
}
