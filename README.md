# order-book

Order book / matching engine. Fall: Java. Winter break: rewrite in C++.

## Log

- 2026-10-25: Order class done; prices stored as long cents to avoid floating-point error.
- 2026-10-31: MyArrayList (dynamic array from scratch, add amortized O(1)) in datastructures/arraylist
- 2026-11-01: OrderBook with price-time matching (linear scan); tested partial fill and multi-level fill.
- 2026-11-21: OrderBook with cancelOrder and printBook; tested cancel of bid, ask, already-filled and unknown id.
- 2026-11-22: MyLinkedList (doubly linked, int) in datastructures/linkedlist; fuzz-tested against java.util.LinkedList (2,000 random sequences). removeFirst is O(1): 400,000 removals took under 1 ms vs 6,776 ms for ArrayList.remove(0). Codeforces part skipped this session.
- 2026-12-19 (made up on 2026-12-31): price-level book. bids/asks are TreeMap<price, ArrayDeque<Order>> (bids in reverse order), so the best price is firstKey() in O(log L) instead of a linear scan; FIFO queue per level gives time priority; empty levels are removed. Old tests give identical output; new tests for FIFO, cancel in the middle of a level, and sweeping two levels. Cross-checked against the old linear-scan version on 3,000 random sequences: identical.
- 2026-12-20 (Java): cancelOrder now uses HashMap id -> order; added test: cancel then send opposite order at same price, no trade. Added English comments to all classes.
- 2026-12-20 (C++, made up on 2026-12-31): started the C++ rewrite in cpp/. Order.h (enum class Side, int64_t cents, const fields, throws std::invalid_argument, operator<< instead of toString) and main.cpp with the same Order tests as Java. Build: g++ -std=c++17 -Wall -Wextra -o orderbook main.cpp (no warnings).
