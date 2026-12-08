package pap.norbert.beadando.rushhour.ui;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.GameMode;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlayerSetupTest {
    @Test
    void computerModeNeedsOnlyOneHumanName() {
        try (Scanner scanner = new Scanner("hibás\n0\n2\nNorbi\n");
                PrintStream output = new PrintStream(new ByteArrayOutputStream())) {
            PlayerSetup setup = new PlayerSetup(scanner, output);
            GameMode mode = setup.readMode();
            assertEquals(GameMode.HUMAN_VS_COMPUTER, mode);
            assertEquals(List.of(new Player("Norbi"), new Player("Gép")), setup.readPlayers(mode));
        }
    }

    @Test
    void humanModeRequestsTwoNames() {
        try (Scanner scanner = new Scanner("1\nNorbi\nAnna\n");
                PrintStream output = new PrintStream(new ByteArrayOutputStream())) {
            PlayerSetup setup = new PlayerSetup(scanner, output);
            GameMode mode = setup.readMode();
            assertEquals(GameMode.HUMAN_VS_HUMAN, mode);
            assertEquals(List.of(new Player("Norbi"), new Player("Anna")), setup.readPlayers(mode));
        }
    }
    @Test
    void retriesBlankNamesAndTrimsAcceptedNames() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner("\n  Norbi  \n   \nAnna\n");
                PrintStream output = new PrintStream(bytes)) {
            List<Player> players = new PlayerSetup(scanner, output).readPlayers();
            assertEquals(List.of(new Player("Norbi"), new Player("Anna")), players);
        }
    }

    @Test
    void missingSecondNameDoesNotCreatePartialPlayerList() {
        try (Scanner scanner = new Scanner("Norbi\n");
                PrintStream output = new PrintStream(new ByteArrayOutputStream())) {
            assertThrows(NoSuchElementException.class,
                    () -> new PlayerSetup(scanner, output).readPlayers());
        }
    }
}
