package pap.norbert.beadando.rushhour.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.XMLStreamWriter;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.SavedGame;
import pap.norbert.beadando.rushhour.model.Vehicle;

public final class GameFileStore {
    public SavedGame load(Path path) throws IOException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        try (var input = Files.newInputStream(path)) {
            XMLStreamReader reader = factory.createXMLStreamReader(input, StandardCharsets.UTF_8.name());
            try {
                return read(reader);
            } finally {
                reader.close();
            }
        } catch (XMLStreamException | IllegalArgumentException exception) {
            throw new IOException("Hibás mérkőzésfájl: " + exception.getMessage(), exception);
        }
    }

    public void save(SavedGame game, Path path) throws IOException {
        Path destination = path.toAbsolutePath().normalize();
        Files.createDirectories(destination.getParent());
        Path temporary = Files.createTempFile(destination.getParent(), ".rushhour-game-", ".tmp");
        try {
            write(game, temporary);
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (XMLStreamException exception) {
            throw new IOException("A mérkőzés mentése nem sikerült.", exception);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private SavedGame read(XMLStreamReader reader) throws XMLStreamException {
        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.DTD) {
                throw new XMLStreamException("DOCTYPE használata nem megengedett.");
            }
            if (event == XMLStreamConstants.START_ELEMENT) {
                break;
            }
        }
        reader.require(XMLStreamConstants.START_ELEMENT, null, "rushhour-game");
        if (!attribute(reader, "version").equals("1")) {
            throw new IllegalArgumentException("Nem támogatott mentési verzió.");
        }
        GameMode mode = GameMode.valueOf(attribute(reader, "mode"));
        int currentPlayer = integer(reader, "currentPlayerIndex");
        reader.nextTag();
        List<Player> players = readPlayers(reader);
        reader.nextTag();
        Board board = readBoard(reader);
        reader.nextTag();
        reader.require(XMLStreamConstants.END_ELEMENT, null, "rushhour-game");
        while (reader.hasNext()) {
            reader.next();
        }
        return new SavedGame(GameState.restore(board, currentPlayer), players, mode);
    }

    private List<Player> readPlayers(XMLStreamReader reader) throws XMLStreamException {
        reader.require(XMLStreamConstants.START_ELEMENT, null, "players");
        List<Player> players = new ArrayList<>();
        while (reader.nextTag() == XMLStreamConstants.START_ELEMENT) {
            reader.require(XMLStreamConstants.START_ELEMENT, null, "player");
            players.add(new Player(reader.getElementText()));
        }
        reader.require(XMLStreamConstants.END_ELEMENT, null, "players");
        return players;
    }

    private Board readBoard(XMLStreamReader reader) throws XMLStreamException {
        reader.require(XMLStreamConstants.START_ELEMENT, null, "board");
        Board board = new Board(integer(reader, "rows"), integer(reader, "columns"));
        while (reader.nextTag() == XMLStreamConstants.START_ELEMENT) {
            reader.require(XMLStreamConstants.START_ELEMENT, null, "vehicle");
            Vehicle vehicle = new Vehicle(attribute(reader, "id"),
                    new Position(integer(reader, "row"), integer(reader, "column")),
                    integer(reader, "length"), Orientation.valueOf(attribute(reader, "orientation")));
            board = board.withVehicle(vehicle);
            reader.nextTag();
            reader.require(XMLStreamConstants.END_ELEMENT, null, "vehicle");
        }
        reader.require(XMLStreamConstants.END_ELEMENT, null, "board");
        return board;
    }

    private String attribute(XMLStreamReader reader, String name) {
        String value = reader.getAttributeValue(null, name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Hiányzó adat: " + name);
        }
        return value;
    }

    private int integer(XMLStreamReader reader, String name) {
        return Integer.parseInt(attribute(reader, name));
    }

    private void write(SavedGame game, Path path) throws IOException, XMLStreamException {
        try (var output = Files.newOutputStream(path)) {
            XMLStreamWriter writer = XMLOutputFactory.newFactory().createXMLStreamWriter(output,
                    StandardCharsets.UTF_8.name());
            try {
                writer.writeStartDocument(StandardCharsets.UTF_8.name(), "1.0");
                writer.writeCharacters("\n");
                writer.writeStartElement("rushhour-game");
                writer.writeAttribute("version", "1");
                writer.writeAttribute("mode", game.mode().name());
                writer.writeAttribute("currentPlayerIndex", Integer.toString(game.state().currentPlayerIndex()));
                writer.writeCharacters("\n  ");
                writer.writeStartElement("players");
                for (Player player : game.players()) {
                    writer.writeCharacters("\n    ");
                    writer.writeStartElement("player");
                    writer.writeCharacters(player.name());
                    writer.writeEndElement();
                }
                writer.writeCharacters("\n  ");
                writer.writeEndElement();
                writeBoard(writer, game.state().board());
                writer.writeCharacters("\n");
                writer.writeEndElement();
                writer.writeEndDocument();
                writer.flush();
            } finally {
                writer.close();
            }
        }
    }

    private void writeBoard(XMLStreamWriter writer, Board board) throws XMLStreamException {
        writer.writeCharacters("\n  ");
        writer.writeStartElement("board");
        writer.writeAttribute("rows", Integer.toString(board.getRows()));
        writer.writeAttribute("columns", Integer.toString(board.getColumns()));
        for (Vehicle vehicle : board.getVehicles()) {
            writer.writeCharacters("\n    ");
            writer.writeEmptyElement("vehicle");
            writer.writeAttribute("id", vehicle.id());
            writer.writeAttribute("row", Integer.toString(vehicle.position().row()));
            writer.writeAttribute("column", Integer.toString(vehicle.position().column()));
            writer.writeAttribute("length", Integer.toString(vehicle.length()));
            writer.writeAttribute("orientation", vehicle.orientation().name());
        }
        writer.writeCharacters("\n  ");
        writer.writeEndElement();
    }
}
