package pap.norbert.beadando.rushhour.ui;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pap.norbert.beadando.rushhour.model.Player;
import pap.norbert.beadando.rushhour.model.Score;
import pap.norbert.beadando.rushhour.io.GameFileStore;
import pap.norbert.beadando.rushhour.io.BoardLoader;
import pap.norbert.beadando.rushhour.model.GameMode;
import pap.norbert.beadando.rushhour.model.GameState;
import pap.norbert.beadando.rushhour.model.SavedGame;
import pap.norbert.beadando.rushhour.repository.ScoreRepository;
import pap.norbert.beadando.rushhour.repository.ScoreStorageException;
import java.util.Scanner;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ConsoleApplicationTest {
    @TempDir
    Path directory;
    private final ScoreRepository scores = mock(ScoreRepository.class);

    private String run(String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(input);
                PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new ConsoleApplication(scanner, output, scores).run();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private String winningInput() throws Exception {
        Path file = directory.resolve("board.txt");
        Files.writeString(file, "6 12\nA 1 1 2 H\nB 2 11 2 H\n");
        return "1\n1\n3\n" + file + "\nNorbi\nAnna\na d 20\n0\n";
    }

    @Test
    void computerOpponentIsSelectableAndItsWinIsSaved() throws Exception {
        Path file = directory.resolve("computer-board.txt");
        Files.writeString(file, "6 12\nA 1 1 2 H\nB 2 11 2 H\n");
        String output = run("1\n2\n3\n" + file + "\nNorbi\na d 1\n0\n");
        assertTrue(output.contains("Győztes: Gép!"));
        assertFalse(output.contains("2. játékos neve:"));
        verify(scores).recordWin(new Player("Gép"));
    }

    @Test
    void savesExactlyOneWinAfterCompletedGame() throws Exception {
        String output = run(winningInput());
        assertTrue(output.contains("Győztes: Norbi!"));
        assertTrue(output.contains("A győzelem bekerült"));
        verify(scores).recordWin(new Player("Norbi"));
        verifyNoMoreInteractions(scores);
    }

    @Test
    void abandonedGameDoesNotSaveAnyWin() {
        run("1\n1\n1\nNorbi\nAnna\nexit\n0\n");
        verifyNoInteractions(scores);
    }

    @Test
    void showsPersistedResultsWithoutStartingGame() {
        when(scores.findAll()).thenReturn(List.of(new Score("Anna", 3)));
        assertTrue(run("2\n0\n").contains("1. Anna — 3"));
        verify(scores).findAll();
    }

    @Test
    void reportsFailedSaveAndStillReturnsToMenu() throws Exception {
        doThrow(new ScoreStorageException("hiba", new Exception())).when(scores).recordWin(any());
        String output = run(winningInput());
        assertTrue(output.contains("Győztes: Norbi!"));
        assertTrue(output.contains("A győzelmet nem sikerült elmenteni"));
        assertFalse(output.contains("A győzelem bekerült"));
    }

    @Test
    void reportsUnavailableScoresWithoutCrashing() {
        when(scores.findAll()).thenThrow(new ScoreStorageException("hiba", new Exception()));
        assertTrue(run("2\n0\n").contains("Az eredménytábla nem olvasható"));
    }

    @Test
    void saveExitAndResumeKeepsSecondPlayerAndRecordsTheirWin() throws Exception {
        Path board = directory.resolve("board.txt");
        Path save = directory.resolve("mérkőzés.xml");
        Files.writeString(board, "6 12\nA 1 1 2 H\nB 2 11 2 H\n");
        String output = run("1\n1\n3\n" + board + "\nNorbi\nAnna\na d 1\nsavegame "
                + save + "\nexit\n3\n" + save + "\nb a 100\n0\n");
        assertTrue(output.contains("Mérkőzés elmentve"));
        assertTrue(output.contains("2. játékos (Anna), parancs:"));
        assertTrue(output.contains("Győztes: Anna!"));
        verify(scores).recordWin(new Player("Anna"));
        verifyNoMoreInteractions(scores);
    }

    @Test
    void resumedComputerTurnRunsWithoutAskingForNewNamesOrMode() throws Exception {
        Path board = directory.resolve("board.txt");
        Path save = directory.resolve("computer.xml");
        Files.writeString(board, "6 12\nA 1 1 2 H\nB 2 11 2 H\n");
        var saved = new SavedGame(GameState.restore(new BoardLoader().load(board), 1),
                List.of(new Player("Norbi"), new Player("Gép")), GameMode.HUMAN_VS_COMPUTER);
        new GameFileStore().save(saved, save);
        String output = run("3\n" + save + "\n0\n");
        assertTrue(output.contains("Gép lépése"));
        assertTrue(output.contains("Győztes: Gép!"));
        assertFalse(output.contains("Játékmód:"));
        assertFalse(output.contains("játékos neve:"));
        verify(scores).recordWin(new Player("Gép"));
    }

    @Test
    void failedLoadReturnsToMenuAndNeverRecordsWin() throws Exception {
        Path invalid = directory.resolve("invalid.xml");
        Files.writeString(invalid, "not xml");
        String output = run("3\n" + directory.resolve("missing.xml") + "\n3\n" + invalid + "\n0\n");
        assertTrue(output.contains("A mérkőzés nem tölthető be"));
        assertTrue(output.endsWith("Választás: "));
        verifyNoInteractions(scores);
    }

    @Test
    void rejectsSavedBoardSmallerThanMinimum() throws Exception {
        Path board = directory.resolve("small.txt");
        Path save = directory.resolve("small.xml");
        Files.writeString(board, "4 8\nA 1 1 2 H\nB 2 7 2 H\n");
        new GameFileStore().save(new SavedGame(new GameState(new BoardLoader().load(board)),
                List.of(new Player("Norbi"), new Player("Anna")), GameMode.HUMAN_VS_HUMAN), save);
        assertTrue(run("3\n" + save + "\n0\n").contains("legalább 6×12"));
        verifyNoInteractions(scores);
    }
}
