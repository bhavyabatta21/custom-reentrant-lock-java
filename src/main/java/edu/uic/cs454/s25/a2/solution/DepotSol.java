package edu.uic.cs454.s25.a2.solution;

import edu.uic.cs454.s25.a2.*;

import java.util.*;
import java.util.concurrent.locks.Lock;

public class DepotSol extends Depot<BusSol, TicketSol> {
    private final Set<BusSol> buses = new HashSet<>();
    private final Map<Integer, TicketSol> tickets = new HashMap<>();
    private final Map<BusSol, List<Action<TicketSol>>> ticketAudits = new HashMap<>();
    private final Map<TicketSol, List<Action<BusSol>>> busAudits = new HashMap<>();

    // Our custom depot-wide lock
    private final Lock depotLock = new LockImpl();

    @Override
    public BusSol createBus(int capacity) {
        depotLock.lock();
        try {
            BusSol bus = new BusSol(capacity);
            buses.add(bus);
            ticketAudits.put(bus, new ArrayList<>());
            return bus;
        } finally {
            depotLock.unlock();
        }
    }

    @Override
    public TicketSol issueTicket(int id) {
        depotLock.lock();
        try {
            if (tickets.containsKey(id)) {
                throw new IllegalArgumentException("Ticket ID must be unique.");
            }
            TicketSol ticket = new TicketSol(id);
            tickets.put(id, ticket);
            busAudits.put(ticket, new ArrayList<>());
            return ticket;
        } finally {
            depotLock.unlock();
        }
    }

    /**
     * 1) Lock the depot first
     * 2) Lock the bus
     * 3) Check that none of the tickets is used/expired or already in another bus
     * 4) Actually board them by calling bus.boardBus
     */
    @Override
    public boolean boardBus(BusSol bus, Set<TicketSol> ticketsToBoard) {
        depotLock.lock();
        try {
            bus.lock.lock();
            try {
                // Check statuses & duplicates
                for (TicketSol ticket : ticketsToBoard) {
                    if (ticket.getStatus() == Ticket.Status.USED
                            || ticket.getStatus() == Ticket.Status.EXPIRED) {
                        return false;
                    }
                    for (BusSol b : buses) {
                        b.lock.lock();
                        try {
                            if (b.getTickets().contains(ticket)) {
                                return false;
                            }
                        } finally {
                            b.lock.unlock();
                        }
                    }
                }

                boolean boarded = bus.boardBus(ticketsToBoard);
                if (boarded) {
                    for (TicketSol ticket : ticketsToBoard) {
                        ticketAudits.get(bus).add(new Action<>(Action.Direction.IN_CIRCULATION, ticket));
                        busAudits.get(ticket).add(new Action<>(Action.Direction.IN_CIRCULATION, bus));
                    }
                }
                return boarded;
            } finally {
                bus.lock.unlock();
            }
        } finally {
            depotLock.unlock();
        }
    }

    /**
     * 1) Lock the depot
     * 2) Acquire both bus locks in a consistent order, to avoid deadlock
     * 3) Transfer
     */
    @Override
    public boolean transferTickets(BusSol from, BusSol to, Set<TicketSol> ticketsToTransfer) {
        depotLock.lock();
        try {
            // Imposed a consistent ordering so two threads don't
            // lock the same pair of buses in opposite order
            Lock firstLock;
            Lock secondLock;
            int compare = System.identityHashCode(from) - System.identityHashCode(to);

            if (compare < 0) {
                firstLock = from.lock;
                secondLock = to.lock;
            } else if (compare > 0) {
                firstLock = to.lock;
                secondLock = from.lock;
            } else {
                // If identityHashCode is the same, just pick "from" first
                firstLock = from.lock;
                secondLock = to.lock;
            }

            firstLock.lock();
            secondLock.lock();
            try {
                return transferTicketsInternal(from, to, ticketsToTransfer);
            } finally {
                secondLock.unlock();
                firstLock.unlock();
            }
        } finally {
            depotLock.unlock();
        }
    }

    private boolean transferTicketsInternal(BusSol from, BusSol to, Set<TicketSol> ticketsToTransfer) {
        if (!from.getTickets().containsAll(ticketsToTransfer)) {
            return false;
        }
        if (to.getTickets().size() + ticketsToTransfer.size() > to.getCapacity()) {
            return false;
        }

        for (TicketSol ticket : ticketsToTransfer) {
            ticketAudits.get(from).add(new Action<>(Action.Direction.MOVED_OUT, ticket));
            busAudits.get(ticket).add(new Action<>(Action.Direction.MOVED_OUT, from));
        }
        from.removeTickets(ticketsToTransfer);

        boolean success = to.boardBus(ticketsToTransfer);
        if (success) {
            for (TicketSol ticket : ticketsToTransfer) {
                ticketAudits.get(to).add(new Action<>(Action.Direction.MOVED_IN, ticket));
                busAudits.get(ticket).add(new Action<>(Action.Direction.MOVED_IN, to));
            }
        }
        return success;
    }

    @Override
    public boolean useTickets(BusSol bus, Set<TicketSol> ticketsToUse) {
        depotLock.lock();
        try {
            bus.lock.lock();
            try {
                if (!bus.getTickets().containsAll(ticketsToUse)) {
                    return false;
                }
                for (TicketSol ticket : ticketsToUse) {
                    ticket.setStatus(Ticket.Status.USED);
                    ticketAudits.get(bus).add(new Action<>(Action.Direction.USED, ticket));
                    busAudits.get(ticket).add(new Action<>(Action.Direction.USED, bus));
                }
                bus.removeTickets(ticketsToUse);
                return true;
            } finally {
                bus.lock.unlock();
            }
        } finally {
            depotLock.unlock();
        }
    }

    @Override
    public boolean expireTickets(BusSol bus, Set<TicketSol> ticketsToExpire) {
        depotLock.lock();
        try {
            bus.lock.lock();
            try {
                if (!bus.getTickets().containsAll(ticketsToExpire)) {
                    return false;
                }
                for (TicketSol ticket : ticketsToExpire) {
                    if (ticket.getStatus() != Ticket.Status.IN_CIRCULATION) {
                        return false;
                    }
                    ticket.setStatus(Ticket.Status.EXPIRED);
                    ticketAudits.get(bus).add(new Action<>(Action.Direction.EXPIRED, ticket));
                    busAudits.get(ticket).add(new Action<>(Action.Direction.EXPIRED, bus));
                }
                bus.removeTickets(ticketsToExpire);

                // Remove expired tickets from our depot records
                tickets.values().removeIf(ticketsToExpire::contains);
                return true;
            } finally {
                bus.lock.unlock();
            }
        } finally {
            depotLock.unlock();
        }
    }

    /**
     * Returns the set of tickets across all buses
     */
    @Override
    public Set<TicketSol> getTickets() {
        depotLock.lock();
        try {
            Set<TicketSol> allTickets = new HashSet<>();
            for (BusSol bus : buses) {
                // lock each bus in turn (reentrant)
                bus.lock.lock();
                try {
                    allTickets.addAll(bus.getTickets());
                } finally {
                    bus.lock.unlock();
                }
            }
            return allTickets;
        } finally {
            depotLock.unlock();
        }
    }

    @Override
    public Set<TicketSol> getTickets(BusSol bus) {
        depotLock.lock();
        try {
            bus.lock.lock();
            try {
                return bus.getTickets();
            } finally {
                bus.lock.unlock();
            }
        } finally {
            depotLock.unlock();
        }
    }

    @Override
    public List<Action<TicketSol>> audit(BusSol bus) {
        depotLock.lock();
        try {
            return ticketAudits.getOrDefault(bus, new ArrayList<>());
        } finally {
            depotLock.unlock();
        }
    }

    @Override
    public List<Action<BusSol>> audit(TicketSol ticket) {
        depotLock.lock();
        try {
            return busAudits.getOrDefault(ticket, new ArrayList<>());
        } finally {
            depotLock.unlock();
        }
    }
}