package edu.uic.cs454.s25.a2.solution;

import edu.uic.cs454.s25.a2.CS454Lock;
import java.util.concurrent.atomic.AtomicInteger;

public class LockImpl extends CS454Lock {
    // state=0 means unlocked, state=1 means locked
    private final AtomicInteger state = new AtomicInteger(0);

    // The thread that currently holds the lock
    private volatile Thread owner = null;

    // How many times the current owner has locked/re-entered (for the entire lock)
    private final AtomicInteger holdCount = new AtomicInteger(0);

    @Override
    public void lock() {
        Thread current = Thread.currentThread();

        // If the same thread already owns, just increment hold count
        if (owner == current) {
            holdCount.incrementAndGet();
            return;
        }

        // For back-off
        int spinCount = 0;
        long nanosDelay = 500; // start ~0.5 microseconds
        while (true) {
            // TTAS step 1: quick read before CAS
            if (state.get() == 0) {
                // TTAS step 2: attempt CAS only if free
                if (state.compareAndSet(0, 1)) {
                    // We got it
                    owner = current;
                    holdCount.set(1);
                    return;
                }
            }

            // CAS failed or lock is obviously held => do an increasing back-off
            spinCount++;

            if (spinCount < 50) {
                // just yield
                Thread.yield();
            } else {
                // short sleep in nanoseconds
                try {
                    Thread.sleep(0, (int) nanosDelay);
                } catch (InterruptedException e) {
                    // ignore or handle interruption
                }
                // double the delay up to some max (e.g. ~500,000 nanos => 0.5ms)
                if (nanosDelay < 500_000) {
                    nanosDelay <<= 1;
                }
                spinCount = 0;
            }
        }
    }

    @Override
    public boolean tryLock() {
        Thread current = Thread.currentThread();

        // If the same thread already owns, increment hold count
        if (owner == current) {
            holdCount.incrementAndGet();
            return true;
        }

        // Attempt single CAS
        if (state.compareAndSet(0, 1)) {
            owner = current;
            holdCount.set(1);
            return true;
        }
        return false;
    }

    @Override
    public void unlock() {
        Thread current = Thread.currentThread();
        if (owner != current) {
            throw new IllegalMonitorStateException("Thread does not own this lock");
        }

        int c = holdCount.get();
        if (c > 1) {
            // Just reduce the re‐entry count
            holdCount.decrementAndGet();
            return;
        }

        // If c == 1, this unlock fully
        owner = null;
        holdCount.set(0);
        state.set(0);
    }

    @Override
    public boolean isReentered() {
        // If holdCount>1 => re‐entered for the entire system
        return holdCount.get() > 1;
    }
}