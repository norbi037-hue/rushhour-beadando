package pap.norbert.beadando.rushhour.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Direction;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.Orientation;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.SavedGame;
import pap.norbert.beadando.rushhour.model.Vehicle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameFileStoreTest {
    @TempDir
    Path directory;
    private final GameFileStore store = new GameFileStore();

    private Board board() {
        return new Board(6, 12)
                .withVehicle(new Vehicle("A", new Position(1, 0), 2, Orientation.HORIZONTAL))
                .withVehicle(new Vehicle("B", new Position(3, 10), 2, Orientation.HORIZONTAL));
    }

    private SavedGame game(int currentPlayer, GameMode mode) {
        return new SavedGame(GameState.restore(board(), currentPlayer),
                List.of(new Player("Árvíz & <Tükör>"), new Player("Anna \"B\"")), mode);
    }

    @Test
    void roundTripKeepsBoardNamesTurnAndBothModes() throws IOException {
        Path path = directory.resolve("mentések/saját játék.xml");
        for (GameMode mode : GameMode.values()) {
            for (int currentPlayer = 0; currentPlayer < 2; currentPlayer++) {
                SavedGame expected = game(currentPlayer, mode);
                store.save(expected, path);
                SavedGame actual = store.load(path);
                assertEquals(expected.players(), actual.players());
                assertEquals(mode, actual.mode());
                assertEquals(expected.state().board(), actual.state().board());
                assertEquals(currentPlayer, actual.state().currentPlayerIndex());
                assertFalse(actual.state().isFinished());
            }
        }
        try (var files = Files.list(path.getParent())) {
            assertEquals(List.of(path), files.toList());
        }
    }

    @Test
    void restoredSecondPlayerCanWinAndCannotMoveOpponentsCar() throws IOException {
        Path path = directory.resolve("game.xml");
        store.save(game(1, GameMode.HUMAN_VS_HUMAN), path);
        GameState state = store.load(path).state();
        assertThrows(IllegalArgumentException.class, () -> state.move("A", Direction.RIGHT, 1));
        assertEquals(1, state.move("B", Direction.LEFT, 100).winnerIndex());
    }

    @ParameterizedTest
    @ValueSource(strings = {"version=\"2\"", "mode=\"UNKNOWN\"", "currentPlayerIndex=\"-1\"",
            "currentPlayerIndex=\"2\"", "currentPlayerIndex=\"sok\"", "rows=\"0\"",
            "columns=\"2147483648\"", "length=\"-1\"", "length=\"1\"", "orientation=\"DIAGONAL\""})
    void rejectsInvalidAttributes(String replacement) throws IOException {
        Path path = directory.resolve("game.xml");
        store.save(game(0, GameMode.HUMAN_VS_HUMAN), path);
        String attribute = replacement.substring(0, replacement.indexOf('='));
        String invalid = Files.readString(path).replaceFirst(attribute + "=\"[^\"]*\"", replacement);
        Files.writeString(path, invalid);
        assertThrows(IOException.class, () -> store.load(path));
    }

    @Test
    void rejectsMissingPlayerHeroAttributeAndOverlappingVehicles() throws IOException {
        Path path = directory.resolve("game.xml");
        store.save(game(0, GameMode.HUMAN_VS_HUMAN), path);
        String valid = Files.readString(path);
        List<String> invalid = List.of(
                valid.replaceFirst("<player>.*?</player>", ""),
                valid.replaceFirst("id=\"A\"", "id=\"C\""),
                valid.replaceFirst("currentPlayerIndex=\"0\"", ""),
                valid.replace("row=\"3\"", "row=\"1\"").replace("column=\"10\"", "column=\"0\""));
        for (String content : invalid) {
            Files.writeString(path, content);
            assertThrows(IOException.class, () -> store.load(path));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "<wrong/>", "<rushhour-game", "<rushhour-game version=\"1\"/>",
            "<!DOCTYPE rushhour-game SYSTEM 'file:///does-not-exist'><rushhour-game/>",
            "<!DOCTYPE rushhour-game [<!ENTITY x 'test'>]><rushhour-game/>",
            "6 12\nA 1 1 2 H"})
    void rejectsMalformedXmlAndDoctype(String content) throws IOException {
        Path path = directory.resolve("invalid.xml");
        Files.writeString(path, content);
        assertThrows(IOException.class, () -> store.load(path));
    }

    @Test
    void ioFailureDoesNotLeaveTemporaryFileOrReplaceExistingDirectory() throws IOException {
        Path path = directory.resolve("occupied");
        Files.createDirectory(path);
        Files.writeString(path.resolve("keep.txt"), "keep");
        assertThrows(IOException.class, () -> store.save(game(0, GameMode.HUMAN_VS_HUMAN), path));
        assertEquals("keep", Files.readString(path.resolve("keep.txt")));
        try (var files = Files.list(directory)) {
            assertEquals(List.of(path), files.toList());
        }
        assertThrows(IOException.class, () -> store.load(directory.resolve("missing.xml")));
    }

    @Test
    void savedGameDefensivelyCopiesPlayersAndRejectsFinishedOrInvalidState() {
        ArrayList<Player> players = new ArrayList<>(game(0, GameMode.HUMAN_VS_HUMAN).players());
        SavedGame saved = new SavedGame(new GameState(board()), players, GameMode.HUMAN_VS_HUMAN);
        players.clear();
        assertEquals(2, saved.players().size());
        assertThrows(UnsupportedOperationException.class, () -> saved.players().clear());
        assertThrows(IllegalArgumentException.class,
                () -> new SavedGame(saved.state(), List.of(), saved.mode()));
        GameState finished = saved.state().move("A", Direction.RIGHT, 100);
        assertTrue(finished.isFinished());
        assertThrows(IllegalArgumentException.class,
                () -> new SavedGame(finished, saved.players(), saved.mode()));
    }
}
