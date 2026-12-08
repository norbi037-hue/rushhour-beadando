package pap.norbert.beadando.rushhour.model;

public record Player(String name) {
    public Player {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A játékos neve nem lehet üres.");
        }
        name = name.trim();
    }
}
