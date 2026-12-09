package pap.norbert.beadando.rushhour.model;

import java.util.Objects;
import java.util.Locale;

public record Vehicle(String id, Position position, int length, Orientation orientation) {

    public Vehicle {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A jármű azonosítója nem lehet üres.");
        }
        id = id.trim().toUpperCase(Locale.ROOT);
        Objects.requireNonNull(position, "A jármű pozícióját meg kell adni.");
        Objects.requireNonNull(orientation, "A jármű irányát meg kell adni.");
        if (length < 2) {
            throw new IllegalArgumentException("A jármű hossza legalább 2 legyen.");
        }
    }

    public boolean occupies(Position cell) {
        if (orientation == Orientation.HORIZONTAL) {
            return cell.row() == position.row()
                    && cell.column() >= position.column()
                    && cell.column() - position.column() < length;
        }
        return cell.column() == position.column()
                && cell.row() >= position.row()
                && cell.row() - position.row() < length;
    }

    public boolean overlaps(Vehicle other) {
        if (orientation == other.orientation()) {
            return occupies(other.position()) || other.occupies(position);
        }

        Position crossing;
        if (orientation == Orientation.HORIZONTAL) {
            crossing = new Position(position.row(), other.position().column());
        } else {
            crossing = new Position(other.position().row(), position.column());
        }
        return occupies(crossing) && other.occupies(crossing);
    }
}
