package pap.norbert.beadando.rushhour.ui;

import java.io.PrintStream;
import pap.norbert.beadando.rushhour.model.Board;
import pap.norbert.beadando.rushhour.model.Position;
import pap.norbert.beadando.rushhour.model.Vehicle;

public final class BoardPrinter {

    private final int leftExitRow;
    private final int rightExitRow;

    public BoardPrinter(Board initialBoard) {
        leftExitRow = heroRow(initialBoard, "B");
        rightExitRow = heroRow(initialBoard, "A");
    }

    public void print(Board board, PrintStream output) {
        int rowWidth = Integer.toString(board.getRows()).length();
        int cellWidth = Integer.toString(board.getColumns()).length();
        for (Vehicle vehicle : board.getVehicles()) {
            cellWidth = Math.max(cellWidth, vehicle.id().length());
        }
        String margin = " ".repeat(rowWidth + 8);
        output.print(margin + " ");
        for (int column = 0; column < board.getColumns(); column++) {
            output.print(padded(Integer.toString(column + 1), cellWidth));
        }
        output.println();
        String border = margin + "+" + "-".repeat((cellWidth + 1) * board.getColumns() + 1) + "+";
        output.println(border);
        for (int row = 0; row < board.getRows(); row++) {
            String label = Integer.toString(row + 1);
            boolean leftExit = row == leftExitRow;
            boolean rightExit = row == rightExitRow;
            output.print(" ".repeat(rowWidth - label.length()) + label + " "
                    + (leftExit ? "B <--  " : "       ") + (leftExit ? " " : "|"));
            for (int column = 0; column < board.getColumns(); column++) {
                output.print(padded(cellValue(board, new Position(row, column)), cellWidth));
            }
            output.println(" " + (rightExit ? " " : "|") + (rightExit ? "  --> A" : ""));
        }
        output.println(border);
    }

    private int heroRow(Board board, String id) {
        return board.getVehicles().stream().filter(vehicle -> vehicle.id().equals(id))
                .mapToInt(vehicle -> vehicle.position().row()).findFirst().orElse(-1);
    }

    private String cellValue(Board board, Position position) {
        for (Vehicle vehicle : board.getVehicles()) {
            if (vehicle.occupies(position)) {
                return vehicle.id();
            }
        }
        return ".";
    }

    private String padded(String value, int width) {
        return " " + " ".repeat(width - value.length()) + value;
    }
}
