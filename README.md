# custom-reentrant-lock-java

A hand-rolled **reentrant lock** in Java with core APIs like `lock()`, `unlock()`, `tryLock()`, and a fast-path `isReentered()`.  
This project represents the next step after my **Concurrent Bus Ticketing System**: moving from a simple serializable baseline to designing my own synchronization primitive.

---

## 🎯 Why I Built This
- To dive deeper into **how locks actually work** under the hood.  
- To learn about the **Java Memory Model** and how happens-before relationships are enforced.  
- To gain **performance intuition** by exploring contention, fairness, and fast-path optimizations.  

---

## 🔁 What Reentrancy Means
- The **same thread** can acquire the lock multiple times without deadlocking itself.  
- A **depth counter** tracks how many times the lock has been acquired.  
- Only when the depth returns to zero does the lock become available to others.  

---

## ✅ Benefits Compared to the Previous Project
- **Finer control** – instead of coarse-grained locking around entire transactions, this gives more flexibility.  
- **Lower contention** – short critical sections reduce blocking under concurrency.  
- **Observability** – tracking ownership and depth makes debugging easier.  

---

## ⚠️ Trade-Offs
- **Increased complexity** – subtle bugs are easier to introduce compared to a simple serializable design.  
- **No guaranteed fairness** – throughput can be prioritized at the expense of starvation risk.  
- **Maintenance cost** – custom primitives need stronger tests and reviews than built-in locks.  

---

## 📊 What I Learned
- How to manage **ownership state and recursion depth** safely.  
- Why **fairness policies** impact performance in highly concurrent workloads.  
- The difference between **fast paths** (re-entry checks) and **slow paths** (contended acquisition).  
- How small design choices in a lock ripple into **system throughput and latency**.  

---

## 🔬 Testing & Validation
- Validated mutual exclusion with multi-threaded counters.  
- Verified reentrancy by allowing nested acquisitions without deadlock.  
- Stress-tested under high contention to understand performance trade-offs.  

---

## 🔮 Future Work
- Add fairness policies (FIFO acquisition).  
- Add support for timed `tryLock`.  
- Extend to condition variables for wait/signal semantics.  
- Instrument the lock with metrics (ownership state, waiting threads, contention stats).  

---

## 🧭 Position in My Concurrency Journey
- **Step 1:** Simple serializable design for correctness.  
- **Step 2 (this project):** Build my own reentrant lock to understand synchronization deeply.  
- **Step 3:** Actor-style async models.  
- **Step 4:** Lock-free, CAS-based non-blocking design.  
