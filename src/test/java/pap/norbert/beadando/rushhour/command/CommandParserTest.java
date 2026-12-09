package pap.norbert.beadando.rushhour.command;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import pap.norbert.beadando.rushhour.model.Direction;
import java.nio.file.Path;
import java.util.List;
import pap.norbert.beadando.rushhour.io.GameFileStore;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;
import pap.norbert.beadando.rushhour.model.Orientation;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @TempDir
    Path directory;

    @Test
    void saveGameKeepsTurnAndWritesNamesAndMode() throws Exception {
        List<Player> players = List.of(new Player("Norbi"), new Player("Anna"));
        CommandParser matchParser = new CommandParser(players, GameMode.HUMAN_VS_HUMAN);
        Path path = directory.resolve("Saját mentés.xml");
        Command command = matchParser.parse("SaVeGaMe \"" + path + "\"");
        GameState state = GameState.restore(new Board(6, 12)
                .withVehicle(new Vehicle("A", new Position(1, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(3, 10), 2, Orientation.HORIZONTAL)), 1);
        assertSame(state, command.execute(state));
        var saved = new GameFileStore().load(path);
        assertEquals(players, saved.players());
        assertEquals(1, saved.state().currentPlayerIndex());
        assertEquals(GameMode.HUMAN_VS_HUMAN, saved.mode());
        assertTrue(command.message().contains("Mérkőzés elmentve"));
        assertEquals(new SaveGameCommand(Path.of("data/game.xml"), players, saved.mode()),
                matchParser.parse("savegame"));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("savegame"));
    }

    @Test
    void parsesSaveWithoutChangingPathCapitalizationOrSpaces() {
        assertEquals(new SaveCommand(Path.of("data/board.txt")), parser.parse("SaVe"));
        assertEquals(new SaveCommand(Path.of("My Maps/Test.txt")), parser.parse("save My Maps/Test.txt"));
        assertEquals(new SaveCommand(Path.of("My Maps/Test.txt")), parser.parse("SAVE \"My Maps/Test.txt\""));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("save \"unmatched"));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("save unmatched\""));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("save \""));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("save \"\""));
    }

    @Test
    void acceptsWhitespaceAndUppercaseDirection() {
        assertEquals(new MoveCommand("AUTO", Direction.RIGHT, 2),
                parser.parse("  aUtO\tJOBB   2  "));
    }

    @ParameterizedTest
    @CsvSource({"W,UP", "w,UP", "fel,UP", "FEL,UP",
            "A,LEFT", "a,LEFT", "bal,LEFT", "BAL,LEFT",
            "S,DOWN", "s,DOWN", "le,DOWN", "LE,DOWN",
            "D,RIGHT", "d,RIGHT", "jobb,RIGHT", "JOBB,RIGHT"})
    void acceptsLetterAndWordDirections(String input, Direction expected) {
        assertEquals(new MoveCommand("A", expected, 2), parser.parse("a " + input + " 2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A", "A jobb", "A D 1 extra", "A körbe 1",
            "A jobb 0", "A D -1", "A jobb 1.5", "A D sok",
            "A jobb 2147483648", "A jobbra 1", "A balra 1"})
    void rejectsMalformedCommands(String input) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(input));
    }
}
