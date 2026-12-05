# Payment tracker
Payment tracker to keep track of the payment history for fraud prevention velocity checks. Supports methods 
to register a payment and get the count of matching payments in a given time window.

## Key Design Considerations
1. For in-memory implementation: ConcurrentHashMap (CHM) that maps a card token to that card payment history 
is a good choice as it provides O(1) time complexity for put and lookup by card token operations.
2. We can use a wrapper class with ReentrantLock (RL) for a payment card history stored as a value in CHM; 
then operations on one card don't lock CHM level bin.

## Approaches with their Time and Space Complexity
* K - number of unique cards
* M - total number of payments across all cards
* N - avg. number of payment events per card token (K = M/N)
* n - Number of matching payments in the queried time window (n <= N)
* e - Number of evicted payments for a given card

| Approach                              | Register               | Get count      |  Eviction      |   Space     | Concurrency Mechanism         |
|---------------------------------------|------------------------|----------------|----------------|-------------|-------------------------------|
|1) CHM + ArrayDeque                    | $O(1)$ amort.          | $O(N)$         | $O(N)$         | $O(M)$      | CHM level bin locks           |
|2) CHM + CardHistory + ArrayDeque      | $O(1)$ amort.          | $O(N)$         | $O(N)$         | $O(M)$      | CHM + RL per card container   |
|3) CHM + CardHistory + ArrayList + BS  | $O(1)$ amort. / $O(N)$ | $O(log N)$     | $O(N)$         | $O(M)$      | CHM + RL per card container   |
|4) CHM + CardHistory + TreeMap         | $O(log N)$             | $O(log N + n)$ | $O(log N + e)$ | $O(M)$      | CHM + RL per card container   |
|5) CHM + CardHistory + Order-Stat Tree | $O(log N)$             | $O(log N)$     | $O(log N + e)$ | $O(M)$      | CHM + RL per card container   |

## Analysis of Each Approach
### 1) CHM + ArrayDeque
- **Concurrency Mechanism:** `ConcurrentHashMap.compute()` / `computeIfPresent()`. Locks the specific hash bin (table node) corresponding to the `cardToken`, striping contention across cards.
- **Pros:** Minimal GC pressure, excellent CPU cache locality, low LoC, rock-solid concurrency.
- **Cons:** No random-access indexing; counting requires an $O(N)$ scan under the bin lock.

### 2) CHM + CardHistory + ArrayDeque
- **Concurrency Mechanism:** Fine-grained explicit RL enclosed within a wrapper class `CardHistory`. The map holds `ConcurrentMap<String, CardHistory>`. All business logic (`register`, `getCardCount`, `evict`) runs under `cardHistory.lock.lock()`.
- **Pros:**
    - **Zero CHM Bin Contention:** Long traversals or evictions on one card never lock the CHM hash bin, eliminating hash collision lock blocking between unrelated cards.
    - **Clean OOP Domain Modeling:** Encapsulates history management, locking, and eviction rules in `CardHistory`.
- **Cons:** Linear $O(N)$ scan for `getCardCount`; slight per-card object overhead for the RL instance.

### 3) CHM + CardHistory + ArrayList + BS
- **Concurrency Mechanism:** Explicit RL enclosed in the `CardHistory` wrapper.
- **Pros:**
  - **Optimal Algorithmic Speed:** $O(1)$ amortized append for in-order inserts + $O(\log N)$ binary search count calculation without scanning elements.
  - **Zero CHM Contention:** Card-level binary search and eviction run independently of CHM hash bins.
  - **Hardware Efficiency:** Sequential array layout provides maximum CPU L1/L2 cache prefetching; evictions use hardware-accelerated `System.arraycopy`.
- **Cons:** Out-of-order inserts require binary search insertion ($O(N)$ shift)

### 4) CHM + CardHistory + TreeMap
- **Concurrency Mechanism:** Explicit RL enclosed in the `CardHistory` wrapper.
- **Pros:**
  - Isolates tree mutations completely from CHM table buckets.
  - Range views via `subMap(from, to)` and fast range clearing via `headMap(cutoffTime).clear()`.
- **Cons:**
  - Standard `TreeMap.subMap()` does not store subtree sizes; counting elements in the range still requires iterating through the values ($O(\log N + n)$).
  - Extra heap allocation due to per-node `TreeMap.Entry` objects.

### 5) CHM + CardHistory + Order-Statistic Tree
- **Concurrency Mechanism:** Explicit RL enclosed in the `CardHistory` wrapper.
- **Pros:** True guaranteed $O(log N)$ for both `register` and `getCardCount`, even with arbitrary out-of-order timestamps. Subtree counts are maintained during tree rotations in $O(1)$, computing `rank(t2) - rank(t1)` in $O(\log N)$ without iterating over elements.
- **Cons:** Not available in standard Java collections (`java.util`). Requires implementing and maintaining a custom balanced BST (~200+ LoC of custom tree logic).