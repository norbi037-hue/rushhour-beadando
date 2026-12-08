package pap.norbert.beadando.rushhour.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;

public final class BoardLoader {

    public Board load(Path path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return read(reader);
        }
    }

    public Board loadDefault() throws IOException {
        InputStream stream = BoardLoader.class.getResourceAsStream("/boards/default.txt");
        if (stream == null) {
            throw new IOException("Az alapértelmezett pályafájl nem található.");
        }
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return read(reader);
        }
    }

    private Board read(BufferedReader reader) throws IOException {
        Board board = null;
        String line;
        int lineNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            line = line.split("#", 2)[0].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] values = line.split("\\s+");
            try {
                if (board == null) {
                    if (values.length != 2) {
                        throw new IllegalArgumentException("Két táblaméret szükséges: sor és oszlop.");
                    }
                    board = new Board(positiveInteger(values[0]), positiveInteger(values[1]));
                } else {
                    board = board.withVehicle(readVehicle(values));
                }
            } catch (IllegalArgumentException exception) {
                throw new IOException("Hibás pályafájl, " + lineNumber + ". sor: "
                        + exception.getMessage(), exception);
            }
        }
        if (board == null) {
            throw new IOException("A pályafájl nem tartalmaz táblaméretet.");
        }
        return board;
    }

    private Vehicle readVehicle(String[] values) {
        if (values.length != 5) {
            throw new IllegalArgumentException("Öt járműadat szükséges: azonosító, sor, oszlop, hossz, H/V.");
        }
        if (values[0].equals(".")) {
            throw new IllegalArgumentException("A pont az üres mező jelölése, nem lehet járműazonosító.");
        }
        Orientation orientation = switch (values[4].toUpperCase(Locale.ROOT)) {
            case "H" -> Orientation.HORIZONTAL;
            case "V" -> Orientation.VERTICAL;
            default -> throw new IllegalArgumentException("Az irány csak H vagy V lehet.");
        };
        Position position = new Position(positiveInteger(values[1]) - 1,
                positiveInteger(values[2]) - 1);
        return new Vehicle(values[0], position, positiveInteger(values[3]), orientation);
    }

    private int positiveInteger(String value) {
        try {
            int number = Integer.parseInt(value);
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Pozitív egész szám szükséges: " + value, exception);
        }
        throw new IllegalArgumentException("Pozitív egész szám szükséges: " + value);
    }
}
