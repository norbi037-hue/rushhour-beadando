package pap.norbert.beadando.rushhour.model;

public final class GameState {
    private final Board board;
    private final int currentPlayerIndex;
    private final int winnerIndex;

    public GameState(Board board) {
        this(board, 0, -1);
        for (String id : new String[]{"A", "B"}) {
            Vehicle hero = board.getVehicles().stream().filter(vehicle -> vehicle.id().equals(id))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException(
                            "A pályán szerepelnie kell az A és B céljárműnek."));
            if (hero.orientation() != Orientation.HORIZONTAL) {
                throw new IllegalArgumentException("Az A és B céljármű legyen vízszintes.");
            }
        }
    }

    private GameState(Board board, int currentPlayerIndex, int winnerIndex) {
        this.board = board;
        this.currentPlayerIndex = currentPlayerIndex;
        this.winnerIndex = winnerIndex;
    }

    public static GameState restore(Board board, int currentPlayerIndex) {
        if (currentPlayerIndex < 0 || currentPlayerIndex > 1) {
            throw new IllegalArgumentException("A soron következő játékos indexe csak 0 vagy 1 lehet.");
        }
        GameState state = new GameState(board);
        return currentPlayerIndex == 0 ? state : state.passTurn();
    }

    public Board board() {
        return board;
    }

    public int currentPlayerIndex() {
        return currentPlayerIndex;
    }

    public int winnerIndex() {
        return winnerIndex;
    }

    public boolean isFinished() {
        return winnerIndex >= 0;
    }

    public GameState passTurn() {
        if (isFinished()) {
            throw new IllegalArgumentException("A játék már véget ért.");
        }
        return new GameState(board, 1 - currentPlayerIndex, -1);
    }

    public GameState move(String vehicleId, Direction direction, int distance) {
        if (isFinished()) {
            throw new IllegalArgumentException("A játék már véget ért.");
        }
        Vehicle vehicle = board.getVehicles().stream()
                .filter(item -> item.id().equalsIgnoreCase(vehicleId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Nincs ilyen azonosítójú jármű."));
        int owner = vehicle.id().equals("A") ? 0 : vehicle.id().equals("B") ? 1 : -1;
        if (owner >= 0 && owner != currentPlayerIndex) {
            throw new IllegalArgumentException("Az ellenfél céljárművét nem mozgathatod.");
        }
        Direction exitDirection = owner == 0 ? Direction.RIGHT : Direction.LEFT;
        long exitDistance = owner == 0
                ? (long) board.getColumns() - vehicle.position().column() - vehicle.length() + 1
                : (long) vehicle.position().column() + 1;
        if (owner >= 0 && direction == exitDirection && distance >= exitDistance) {
            int toEdge = (int) exitDistance - 1;
            Board atEdge = toEdge == 0 ? board : board.move(vehicleId, direction, toEdge);
            return new GameState(atEdge.withoutVehicle(vehicleId), currentPlayerIndex, owner);
        }
        Board moved = board.move(vehicleId, direction, distance);
        return new GameState(moved, 1 - currentPlayerIndex, -1);
    }
}
