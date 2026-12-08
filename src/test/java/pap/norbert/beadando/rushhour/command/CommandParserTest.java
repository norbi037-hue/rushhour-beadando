package pap.norbert.beadando.rushhour.command;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import pap.norbert.beadando.rushhour.model.Direction;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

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
