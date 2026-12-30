package software.ulpgc.chess.architecture.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Game implements Iterable<Position> {
    private final List<Move> moves;
    private final List<Observer> observers;
    private Position current;

    public Game() {
        this(Position.starting());
    }

    public Game(Position initial) {
        this(initial, List.of());
    }

    public Game(Position initial, List<Move> moves) {
        this.moves = new ArrayList<>(moves);
        this.observers = new ArrayList<>();
        this.current = initial;
    }

    public Game add(Move move) throws MoveException {
        return add(move, move.promotion());
    }

    public Game add(Move move, String promotion) throws MoveException {
        for (Observer observer : observers) observer.check(move);
        this.current = this.current.apply(move, promotion);
        this.moves.add(move);
        return this;
    }

    public Game add(Observer observer) {
        this.observers.add(observer);
        return this;
    }

    public List<Move> moves() {
        return List.copyOf(moves);
    }

    @Override
    public Iterator<Position> iterator() {
        return List.of(current).iterator();
    }

    public Position position() {
        return current;
    }
}
