import java.util.ArrayList;
import java.util.HashMap;

/**
 * Order book with price-time priority matching.
 *
 * Current design (simple version):
 *  - bids / asks are unsorted ArrayLists; the best match is found by a
 *    linear scan (findBestMatch), so matching is O(n).
 *  - ordersById maps id -> order for every order resting in the book,
 *    so cancelOrder can find an order without scanning.
 *
 * INVARIANT: an order is in ordersById  <=>  it is in bids or asks.
 *  - order enters the book (rests)       -> put into ordersById
 *  - order leaves the book (fully filled
 *    or cancelled)                       -> remove from ordersById
 *
 * Assumes ids are unique (not checked yet: a duplicate id would overwrite
 * the old entry in ordersById).
 *
 * TODO: price-level book (TreeMap price -> FIFO queue) to make matching fast.
 */
public class OrderBook {
    private final ArrayList<Order> bids = new ArrayList<>();  // resting BUY orders (unsorted)
    private final ArrayList<Order> asks = new ArrayList<>();  // resting SELL orders (unsorted)
    private final HashMap<Long, Order> ordersById = new HashMap<>();  // id -> resting order

    /**
     * Adds a new order: first match it against the opposite side,
     * then rest whatever quantity is left in the book.
     * Prints one "TRADE qty @ price" line per fill. Trade price = resting order's price.
     */
    public void addOrder(Order incoming) {
        // Keep matching while the incoming order still has quantity
        // and there is a resting order on the other side at an acceptable price.
        while (incoming.getQuantity() > 0) {
            Order best = findBestMatch(incoming);
            if (best == null) {
                break;  // nothing crosses: stop matching
            }

            // Fill as much as both sides allow.
            long qty = Math.min(incoming.getQuantity(), best.getQuantity());
            System.out.println("TRADE " + qty + " @ " + best.getPrice());
            incoming.reduceQuantity(qty);
            best.reduceQuantity(qty);

            // Resting order fully filled -> it leaves the book (list AND map).
            if (best.getQuantity() == 0) {
                if (best.getSide() == Order.Side.BUY) {
                    bids.remove(best);
                } else {
                    asks.remove(best);
                }
                ordersById.remove(best.getId());
            }
        }
        // Leftover quantity rests in the book (list AND map).
        if (incoming.getQuantity() > 0) {
            if (incoming.getSide() == Order.Side.BUY) {
                bids.add(incoming);
            } else {
                asks.add(incoming);
            }
            ordersById.put(incoming.getId(), incoming);
        }
    }

    /**
     * Returns the best resting order on the opposite side that crosses
     * the incoming order's price, or null if none.
     *  - incoming BUY:  lowest ask with price <= buy price
     *  - incoming SELL: highest bid with price >= sell price
     * Ties at the same price go to the smaller sequence (arrived first).
     * Linear scan: O(n).
     */
    public Order findBestMatch(Order incoming) {
        Order best = null;
        if (incoming.getSide() == Order.Side.BUY) {
            for (Order o : asks) {
                if (o.getPrice() <= incoming.getPrice()) {
                    if (best == null || o.getPrice() < best.getPrice() || (o.getPrice() == best.getPrice() && o.getSequence() < best.getSequence())) {
                        best = o;
                    }
                }
            }
        } else {
            for (Order o : bids) {
                if (o.getPrice() >= incoming.getPrice()) {
                    if (best == null || o.getPrice() > best.getPrice() || (o.getPrice() == best.getPrice() && o.getSequence() < best.getSequence())) {
                        best = o;
                    }
                }
            }
        }
        return best;
    }

    /**
     * Cancels a resting order by id.
     * Returns true if it was in the book and is now removed,
     * false if the id is unknown, already filled, or already cancelled.
     * Lookup is O(1) via the map; removing from the ArrayList is still O(n).
     */
    public boolean cancelOrder(long id) {
        Order o = ordersById.remove(id);  // null if the id is not in the book
        if (o == null) {
            return false;
        } else {
            // Also remove it from its side's list, otherwise it could still match.
            if (o.getSide() == Order.Side.BUY) {
                bids.remove(o);
            } else {
                asks.remove(o);
            }
            return true;
        }
        
    }

    /**
     * Prints the book: asks from lowest price up, then bids from highest
     * price down; same price -> earlier sequence first.
     * Sorts copies so the real lists are not changed.
     * Format per line: id price quantity (price in cents).
     */
    public void printBook() {
        ArrayList<Order> sortedBids = new ArrayList<>(bids);
        ArrayList<Order> sortedAsks = new ArrayList<>(asks);

        // Asks: price ascending, then sequence ascending.
        sortedAsks.sort((a, b) -> {
            if (a.getPrice() != b.getPrice()) {
                return Long.compare(a.getPrice(), b.getPrice());
            }

            return Long.compare(a.getSequence(), b.getSequence());
        });

        // Bids: price descending (b before a), then sequence ascending.
        sortedBids.sort((a,b) -> {
            if (a.getPrice() != b.getPrice()) {
                return Long.compare(b.getPrice(), a.getPrice());
            }

            return Long.compare(a.getSequence(), b.getSequence());
        });

        System.out.println("=== ASKS ===");
        for (Order o : sortedAsks) {
            System.out.println(o.getId() + " " + o.getPrice()+ " " + o.getQuantity());
        }
        System.out.println("=== BIDS ===");
        for (Order o : sortedBids) {
            System.out.println(o.getId() + " " + o.getPrice() + " " + o.getQuantity());
        }
    }
}
