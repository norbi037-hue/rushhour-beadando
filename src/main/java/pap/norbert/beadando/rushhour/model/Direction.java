package pap.norbert.beadando.rushhour.model;

public enum Direction {
    UP(-1, 0, Orientation.VERTICAL),
    DOWN(1, 0, Orientation.VERTICAL),
    LEFT(0, -1, Orientation.HORIZONTAL),
    RIGHT(0, 1, Orientation.HORIZONTAL);

    private final int rowChange;
    private final int columnChange;
    private final Orientation orientation;

    Direction(int rowChange, int columnChange, Orientation orientation) {
        this.rowChange = rowChange;
        this.columnChange = columnChange;
        this.orientation = orientation;
    }

    public int rowChange() {
        return rowChange;
    }

    public int columnChange() {
        return columnChange;
    }

    public Orientation orientation() {
        return orientation;
    }
}
