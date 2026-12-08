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
}
