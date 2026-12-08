package pap.norbert.beadando.rushhour.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class Board {

    private final int rows;
    private final int columns;
    private final List<Vehicle> vehicles;

    public Board(int rows, int columns) {
        this(rows, columns, List.of());
    }

    private Board(int rows, int columns, List<Vehicle> vehicles) {
        if (rows <= 0 || columns <= 0) {
            throw new IllegalArgumentException(
                    "A tábla sorainak és oszlopainak száma legyen pozitív."
            );
        }
        this.rows = rows;
        this.columns = columns;
        this.vehicles = List.copyOf(vehicles);
    }

    public int getRows() {
        return rows;
    }

    public int getColumns() {
        return columns;
    }

    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    public Board withVehicle(Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "A járművet meg kell adni.");
        if (!fits(vehicle)) {
            throw new IllegalArgumentException("A jármű kilógna a tábláról.");
        }

        for (Vehicle existing : vehicles) {
            if (existing.id().equals(vehicle.id())) {
                throw new IllegalArgumentException("Már van ilyen azonosítójú jármű.");
            }
            if (existing.overlaps(vehicle)) {
                throw new IllegalArgumentException("A jármű foglalt mezőre kerülne.");
            }
        }

        List<Vehicle> updated = new ArrayList<>(vehicles);
        updated.add(vehicle);
        return new Board(rows, columns, updated);
    }

    public Board move(String vehicleId, Direction direction, int distance) {
        Objects.requireNonNull(direction, "A mozgás irányát meg kell adni.");
        if (distance <= 0) {
            throw new IllegalArgumentException("A lépéshossz legyen pozitív egész szám.");
        }
        Vehicle vehicle = vehicles.stream()
                .filter(item -> item.id().equalsIgnoreCase(vehicleId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Nincs ilyen azonosítójú jármű."));
        if (vehicle.orientation() != direction.orientation()) {
            throw new IllegalArgumentException("A jármű csak a saját tengelye mentén mozgatható.");
        }

        long row = vehicle.position().row() + (long) direction.rowChange() * distance;
        long column = vehicle.position().column() + (long) direction.columnChange() * distance;
        if (row < 0 || row >= rows || column < 0 || column >= columns) {
            throw new IllegalArgumentException("A jármű kilógna a tábláról.");
        }
        Vehicle moved = new Vehicle(vehicle.id(), new Position((int) row, (int) column),
                vehicle.length(), vehicle.orientation());
        if (!fits(moved)) {
            throw new IllegalArgumentException("A jármű kilógna a tábláról.");
        }

        Position pathStart = new Position(Math.min(vehicle.position().row(), (int) row),
                Math.min(vehicle.position().column(), (int) column));
        Vehicle path = new Vehicle(vehicle.id(), pathStart,
                vehicle.length() + distance, vehicle.orientation());
        for (Vehicle other : vehicles) {
            if (!other.id().equalsIgnoreCase(vehicleId) && path.overlaps(other)) {
                throw new IllegalArgumentException("A jármű útját egy másik jármű akadályozza.");
            }
        }

        List<Vehicle> updated = new ArrayList<>(vehicles);
        updated.set(vehicles.indexOf(vehicle), moved);
        return new Board(rows, columns, updated);
    }

    public Board withoutVehicle(String vehicleId) {
        List<Vehicle> remaining = vehicles.stream()
                .filter(vehicle -> !vehicle.id().equalsIgnoreCase(vehicleId)).toList();
        if (remaining.size() == vehicles.size()) {
            throw new IllegalArgumentException("Nincs ilyen azonosítójú jármű.");
        }
        return new Board(rows, columns, remaining);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Board board)) {
            return false;
        }
        return rows == board.rows && columns == board.columns
                && Set.copyOf(vehicles).equals(Set.copyOf(board.vehicles));
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows, columns, Set.copyOf(vehicles));
    }

    public boolean contains(Position position) {
        return position.row() < rows && position.column() < columns;
    }

    public boolean fits(Vehicle vehicle) {
        Position start = vehicle.position();
        if (!contains(start)) {
            return false;
        }

        if (vehicle.orientation() == Orientation.HORIZONTAL) {
            return vehicle.length() <= columns - start.column();
        }
        return vehicle.length() <= rows - start.row();
    }
}
