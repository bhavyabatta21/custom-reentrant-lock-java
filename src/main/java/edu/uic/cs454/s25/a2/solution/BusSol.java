package edu.uic.cs454.s25.a2.solution;

import edu.uic.cs454.s25.a2.*;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.locks.Lock;

public class BusSol implements Bus {
    private final int capacity;
    private final Set<TicketSol> tickets;
    final Lock lock = new LockImpl();

    public BusSol(int capacity) {
        this.capacity = capacity;
        this.tickets = new HashSet<>();
    }

    /**
     * Called internally (from DepotSol) once we've already locked
     * the BusSol.lock. Returns false if we cannot add them.
     */
    public boolean boardBus(Set<TicketSol> newTickets) {
        lock.lock();
        try {
            if (tickets.size() + newTickets.size() > capacity) {
                return false;
            }
            for (TicketSol ticket : newTickets) {

                if (tickets.contains(ticket)
                        || (ticket.getStatus() != Ticket.Status.ISSUED
                        && ticket.getStatus() != Ticket.Status.IN_CIRCULATION)) {
                    return false;
                }
            }
            tickets.addAll(newTickets);
            for (TicketSol ticket : newTickets) {
                ticket.setStatus(Ticket.Status.IN_CIRCULATION);
            }
            return true;
        } finally {
            lock.unlock();
        }
    }

    public boolean removeTickets(Set<TicketSol> ticketsToRemove) {
        lock.lock();
        try {
            if (!tickets.containsAll(ticketsToRemove)) {
                return false;
            }
            tickets.removeAll(ticketsToRemove);
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns a fresh copy of the tickets.  We do lock/unlock inside,
     * but typically DepotSol also locks the bus prior to calling this.
     */
    public Set<TicketSol> getTickets() {
        lock.lock();
        try {
            return new HashSet<>(tickets);
        } finally {
            lock.unlock();
        }
    }

    public int getCapacity() {
        return this.capacity;
    }
}