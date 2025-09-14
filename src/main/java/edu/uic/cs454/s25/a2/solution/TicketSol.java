package edu.uic.cs454.s25.a2.solution;

import edu.uic.cs454.s25.a2.Ticket;
import java.util.concurrent.locks.Lock;

public class TicketSol implements Ticket {
    private final int id;
    private Status status;
    private final Lock lock = new LockImpl(); // Using custom lock

    public TicketSol(int id) {
        this.id = id;
        this.status = Status.ISSUED;
    }

    public Status getStatus() {
        lock.lock();
        try {
            return status;
        } finally {
            lock.unlock();
        }
    }

    public void setStatus(Status newStatus) {
        lock.lock();
        try {
            if (status == Status.USED || status == Status.EXPIRED) {
                throw new IllegalStateException("Ticket cannot change status once used or expired.");
            }
            this.status = newStatus;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean equals(Object obj) {
        lock.lock();
        try {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            TicketSol other = (TicketSol) obj;
            return id == other.id;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    public int getId() {
        return id;
    }

}