package pap.norbert.beadando.rushhour.model;

public record Position(int row, int column) {

    public Position {
        if (row < 0 || column < 0) {
            throw new IllegalArgumentException(
                    "A sor és az oszlop nem lehet negatív."
            );
        }
    }
}
