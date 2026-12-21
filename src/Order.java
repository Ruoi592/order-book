/**
 * A single limit order.
 *
 * Prices are stored as long cents (e.g. 50.25 -> 5025) to avoid
 * floating-point rounding errors.
 * Only quantity can change after creation (it shrinks as the order fills);
 * every other field is final.
 */
public class Order {
    public enum Side { BUY, SELL}

    private final long id;        // unique id, used to look the order up (e.g. to cancel it)
    private final Side side;      // BUY (bid) or SELL (ask)
    private final long price;     // limit price in cents
    private long quantity;        // remaining (unfilled) quantity
    private final long sequence;  // arrival order: smaller = arrived earlier (time priority)

    // Rejects non-positive price or quantity.
    public Order(long id, Side side, long price, long quantity, long sequence) {
        if (price <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("price and quantity must be positive");
        }
        this.id = id;
        this.side = side;
        this.price = price;
        this.quantity = quantity;
        this.sequence = sequence;
    }

    public long getId() {return id; }
    public Side getSide() {return side;}
    public long getPrice() {return price;} 
    public long getQuantity() {return quantity;}
    public long getSequence() {return sequence;}

    // Called when part (or all) of this order is filled.
    // amount must be > 0 and <= remaining quantity.
    public void reduceQuantity(long amount) {
        if (amount <= 0 || amount > quantity) {
            throw new IllegalArgumentException("invalid amount");
        }
        quantity -= amount;
    }

    @Override public String toString() {
        return side + " " + quantity + " @ " + price +" (id =" + id + ")";
    }
}
