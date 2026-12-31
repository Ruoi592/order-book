/**
 * Manual tests. Run and compare the output with the expected values
 * written in the comments.
 */
public class Main {
    public static void main(String[] args) {
        // --- Order basics ---
        Order buy = new Order(1, Order.Side.BUY, 5025, 100, 1);
        Order sell = new Order(2, Order.Side.SELL, 5000, 40, 2);
        System.out.println(buy);
        System.out.println(sell);

        // Quantity 0 must be rejected.
        try {
            new Order(3, Order.Side.BUY, 5025, 0, 3);
            System.out.println("ERROR: should have thrown");
        } catch (IllegalArgumentException e) {
            System.out.println("OK, exception: " + e.getMessage());
        }

        System.out.println("--- OrderBook tests ---");
        OrderBook book = new OrderBook();
        // Case 1: partial fill. BUY 100 @ 5025, then SELL 40 @ 5000
        // -> TRADE 40 @ 5025, order 1 rests with 60 left.
        book.addOrder(new Order(1, Order.Side.BUY, 5025, 100, 1));
        book.addOrder(new Order(2, Order.Side.SELL, 5000, 40, 2));

        // Case 2: no cross. SELL 10 @ 5100 is above the best bid -> rests.
        book.addOrder(new Order(3, Order.Side.SELL, 5100, 10, 3));

        // Case 3: one BUY sweeps several price levels.
        // BUY 50 @ 5040 -> TRADE 30 @ 5030 (order 4 gone), TRADE 20 @ 5040 (order 5 has 10 left).
        book.addOrder(new Order(4, Order.Side.SELL, 5030, 30, 4));
        book.addOrder(new Order(5, Order.Side.SELL, 5040, 30, 5));
        book.addOrder(new Order(6, Order.Side.BUY, 5040, 50, 6));

        // Cancel tests.
        // Expected book before: ASKS 5 5040 10, 3 5100 10 | BIDS 1 5025 60
        book.printBook();
        System.out.println("cancel 3: " + book.cancelOrder(3));      // true  (resting ask)
        System.out.println("cancel 1: " + book.cancelOrder(1));      // true  (resting bid)
        System.out.println("cancel 4: " + book.cancelOrder(4));      // false (already fully filled)
        System.out.println("cancel 999: " + book.cancelOrder(999));  // false (unknown id)
        System.out.println("cancel 3: " + book.cancelOrder(3));      // false (already cancelled)
        // Expected: ASKS 5 5040 10 | BIDS empty
        book.printBook();

        // A cancelled order must not trade anymore.
        // BUY 7 rests, gets cancelled, then SELL 8 at the same price arrives:
        // expected NO "TRADE" line, and SELL 8 rests in the book.
        System.out.println("--- cancel then opposite order ---");
        book.addOrder(new Order(7, Order.Side.BUY, 5000, 20, 7));
        book.printBook();                                            // BIDS: 7 5000 20
        System.out.println("cancel 7: " + book.cancelOrder(7));      // true

        book.addOrder(new Order(8, Order.Side.SELL, 5000, 20, 8));
        // Expected: ASKS 8 5000 20, 5 5040 10 | BIDS empty
        book.printBook();

        // --- Price-level book tests (2026-12-19) ---
        System.out.println("--- price levels ---");
        OrderBook book2 = new OrderBook();
        // Three BUYs at the same price form one level (FIFO: 10, 11, 12),
        // plus one BUY at a lower price.
        book2.addOrder(new Order(10, Order.Side.BUY, 5000, 10, 10));
        book2.addOrder(new Order(11, Order.Side.BUY, 5000, 20, 11));
        book2.addOrder(new Order(12, Order.Side.BUY, 5000, 30, 12));
        book2.addOrder(new Order(13, Order.Side.BUY, 4990, 5, 13));
        System.out.println("bestBid: " + book2.bestBid());           // 5000
        System.out.println("bestAsk: " + book2.bestAsk());           // -1 (no asks)

        // Cancel from the MIDDLE of a level.
        System.out.println("cancel 11: " + book2.cancelOrder(11));    // true
        // Expected BIDS: 10 5000 10, 12 5000 30, 13 4990 5
        book2.printBook();

        // Time priority inside a level: order 10 (older) trades before 12.
        // SELL 15 @ 4990 -> TRADE 10 @ 5000 (order 10 gone), TRADE 5 @ 5000 (order 12 has 25 left)
        book2.addOrder(new Order(14, Order.Side.SELL, 4990, 15, 14));

        // Sweep two levels; each level must disappear once it is empty.
        // SELL 30 @ 4990 -> TRADE 25 @ 5000, TRADE 5 @ 4990, nothing rests.
        book2.addOrder(new Order(15, Order.Side.SELL, 4990, 30, 15));
        System.out.println("bestBid: " + book2.bestBid());           // -1 (both levels removed)
        System.out.println("cancel 12: " + book2.cancelOrder(12));    // false (already filled)
        // Expected: ASKS empty | BIDS empty
        book2.printBook();
    }
}
