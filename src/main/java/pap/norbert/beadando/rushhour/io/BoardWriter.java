package pap.norbert.beadando.rushhour.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Orientation;

public final class BoardWriter {
    public void save(Board board, Path path) throws IOException {
        Path destination = path.toAbsolutePath().normalize();
        Files.createDirectories(destination.getParent());
        Path temporary = Files.createTempFile(destination.getParent(), ".rushhour-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                writer.write(board.getRows() + " " + board.getColumns());
                writer.newLine();
                for (var vehicle : board.getVehicles()) {
                    writer.write(vehicle.id() + " " + (vehicle.position().row() + 1) + " "
                            + (vehicle.position().column() + 1) + " " + vehicle.length() + " "
                            + (vehicle.orientation() == Orientation.HORIZONTAL ? "H" : "V"));
                    writer.newLine();
                }
            }
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
