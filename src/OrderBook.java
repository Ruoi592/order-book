import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Order book with price-time priority matching, organised by price level.
 *
 * Design:
 *  - bids / asks are TreeMaps: price -> FIFO queue of orders at that price
 *    (a "price level"). A TreeMap keeps its keys sorted, so the best price
 *    is always the first key:
 *      asks: natural order (lowest price first)
 *      bids: reverse order (highest price first)
 *  - Inside one level the ArrayDeque is a FIFO queue: new orders join the
 *    back (offerLast), matching takes from the front (peekFirst/pollFirst).
 *    So the order that arrived first at a price trades first (time priority)
 *    without comparing sequence numbers.
 *  - ordersById maps id -> order for every order resting in the book,
 *    so cancelOrder can find an order (and its price level) without scanning.
 *
 * Costs (L = number of price levels, k = orders at one level):
 *  - best price lookup: O(log L)   (was O(n) linear scan)
 *  - add a resting order: O(log L)
 *  - one fill: O(log L)
 *  - cancel: O(log L + k)  (removing from the middle of a deque is O(k))
 *
 * INVARIANTS:
 *  1. an order is in ordersById  <=>  it is in some level of bids or asks.
 *  2. no level is ever empty: when its last order leaves, the level
 *     (the TreeMap key) is removed too. Otherwise firstEntry() could
 *     return an empty level.
 *
 * Assumes ids are unique (not checked yet).
 */
public class OrderBook {
    // resting BUY orders, highest price first
    private final TreeMap<Long, ArrayDeque<Order>> bids = new TreeMap<>(Collections.reverseOrder());
    // resting SELL orders, lowest price first
    private final TreeMap<Long, ArrayDeque<Order>> asks = new TreeMap<>();
    // id -> resting order
    private final HashMap<Long, Order> ordersById = new HashMap<>();

    /**
     * Adds a new order: first match it against the opposite side,
     * then rest whatever quantity is left in the book.
     * Prints one "TRADE qty @ price" line per fill. Trade price = resting order's price.
     */
    public void addOrder(Order incoming) {
        boolean isBuy = incoming.getSide() == Order.Side.BUY;
        // The side we match against.
        TreeMap<Long, ArrayDeque<Order>> opposite = isBuy ? asks : bids;

        while (incoming.getQuantity() > 0 && !opposite.isEmpty()) {
            // Best level on the other side = first key of its TreeMap.
            Map.Entry<Long, ArrayDeque<Order>> bestLevel = opposite.firstEntry();
            long bestPrice = bestLevel.getKey();

            // Does the price cross?
            //  incoming BUY  needs bestAsk <= buy price
            //  incoming SELL needs bestBid >= sell price
            boolean crosses = isBuy ? bestPrice <= incoming.getPrice()
                                    : bestPrice >= incoming.getPrice();
            if (!crosses) {
                break;  // best level does not cross -> no worse level can either
            }

            ArrayDeque<Order> queue = bestLevel.getValue();
            Order resting = queue.peekFirst();  // oldest order at this price

            // Fill as much as both sides allow.
            long qty = Math.min(incoming.getQuantity(), resting.getQuantity());
            System.out.println("TRADE " + qty + " @ " + bestPrice);
            incoming.reduceQuantity(qty);
            resting.reduceQuantity(qty);

            // Resting order fully filled -> it leaves the queue AND the map.
            if (resting.getQuantity() == 0) {
                queue.pollFirst();
                ordersById.remove(resting.getId());
                // Keep invariant 2: drop the level when it becomes empty.
                if (queue.isEmpty()) {
                    opposite.remove(bestPrice);
                }
            }
        }

        // Leftover quantity rests at the back of its price level.
        if (incoming.getQuantity() > 0) {
            TreeMap<Long, ArrayDeque<Order>> own = isBuy ? bids : asks;
            // Create the level if this is the first order at this price.
            own.computeIfAbsent(incoming.getPrice(), p -> new ArrayDeque<>())
               .offerLast(incoming);
            ordersById.put(incoming.getId(), incoming);
        }
    }

    /**
     * Cancels a resting order by id.
     * Returns true if it was in the book and is now removed,
     * false if the id is unknown, already filled, or already cancelled.
     */
    public boolean cancelOrder(long id) {
        Order o = ordersById.remove(id);  // null if the id is not in the book
        if (o == null) {
            return false;
        }
        // The order knows its side and price, so we can go straight to its level.
        TreeMap<Long, ArrayDeque<Order>> side = o.getSide() == Order.Side.BUY ? bids : asks;
        ArrayDeque<Order> queue = side.get(o.getPrice());
        queue.remove(o);  // O(k): scans this one level only
        if (queue.isEmpty()) {
            side.remove(o.getPrice());  // invariant 2
        }
        return true;
    }

    /** Best (highest) bid price, or -1 if there are no bids. */
    public long bestBid() {
        return bids.isEmpty() ? -1 : bids.firstKey();
    }

    /** Best (lowest) ask price, or -1 if there are no asks. */
    public long bestAsk() {
        return asks.isEmpty() ? -1 : asks.firstKey();
    }

    /**
     * Prints the book: asks from lowest price up, then bids from highest
     * price down; same price -> earlier order first.
     * No sorting needed any more: iterating a TreeMap visits keys in its
     * order, and iterating a deque goes front (oldest) to back.
     * Format per line: id price quantity (price in cents).
     */
    public void printBook() {
        System.out.println("=== ASKS ===");
        printSide(asks);
        System.out.println("=== BIDS ===");
        printSide(bids);
    }

    private void printSide(TreeMap<Long, ArrayDeque<Order>> side) {
        for (Map.Entry<Long, ArrayDeque<Order>> level : side.entrySet()) {
            for (Order o : level.getValue()) {
                System.out.println(o.getId() + " " + o.getPrice() + " " + o.getQuantity());
            }
        }
    }
}
