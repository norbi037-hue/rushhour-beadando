package pap.norbert.beadando.rushhour.command;

import java.util.Locale;
import java.nio.file.Path;
import pap.norbert.beadando.rushhour.model.Direction;

public final class CommandParser {

    public Command parse(String input) {
        String trimmed = input.trim();
        String[] commandParts = trimmed.split("\\s+", 2);
        if (commandParts[0].equalsIgnoreCase("save")) {
            String path = commandParts.length == 1 ? "data/board.txt" : commandParts[1].trim();
            boolean startsWithQuote = path.startsWith("\"");
            boolean endsWithQuote = path.endsWith("\"");
            if (startsWithQuote != endsWithQuote || (startsWithQuote && path.length() == 1)) {
                throw new IllegalArgumentException("A fájlútvonal idézőjelei nem megfelelőek.");
            }
            if (startsWithQuote) {
                path = path.substring(1, path.length() - 1);
            }
            if (path.isBlank()) {
                throw new IllegalArgumentException("A mentési fájl útvonala nem lehet üres.");
            }
            return new SaveCommand(Path.of(path));
        }
        String[] parts = trimmed.split("\\s+");
        if (parts.length != 3) {
            throw new IllegalArgumentException("A lépés formátuma: jármű irány lépéshossz.");
        }
        Direction direction = switch (parts[1].toLowerCase(Locale.ROOT)) {
            case "w", "fel" -> Direction.UP;
            case "s", "le" -> Direction.DOWN;
            case "a", "bal" -> Direction.LEFT;
            case "d", "jobb" -> Direction.RIGHT;
            default -> throw new IllegalArgumentException(
                    "Az irány: W/fel, A/bal, S/le vagy D/jobb.");
        };
        int distance;
        try {
            distance = Integer.parseInt(parts[2]);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("A lépéshossz legyen pozitív egész szám.", exception);
        }
        if (distance <= 0) {
            throw new IllegalArgumentException("A lépéshossz legyen pozitív egész szám.");
        }
        return new MoveCommand(parts[0].toUpperCase(Locale.ROOT), direction, distance);
    }
}
