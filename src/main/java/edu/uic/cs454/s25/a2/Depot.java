package edu.uic.cs454.s25.a2;

import edu.uic.cs454.s25.a2.solution.DepotSol;
import edu.uic.cs454.s25.a2.solution.LockImpl;

import java.util.List;
import java.util.Set;

public abstract class Depot<B extends Bus, T extends Ticket> {
    public static Depot<?, ?> createDepot() { return new DepotSol(); }

    public static CS454Lock createLock() {
        return new LockImpl();
    }

    public abstract B createBus(int capacity);

    public abstract T issueTicket(int id);

    public abstract boolean boardBus(B bus, Set<T> tickets);

    public abstract boolean transferTickets(B from, B to, Set<T> tickets);

    public abstract boolean useTickets(B bus, Set<T> tickets);

    public abstract boolean expireTickets(B bus, Set<T> tickets);

    public abstract Set<T> getTickets();

    public abstract Set<T> getTickets(B bus);

    public abstract List<Action<T>> audit(B bus);

    public abstract List<Action<B>> audit(T ticket);
}
