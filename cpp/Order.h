// A single limit order (C++ version of src/Order.java).
//
// Prices are stored as int64_t cents (e.g. 50.25 -> 5025) to avoid
// floating-point rounding errors, same as the Java version.
// Only quantity can change after creation; every other field is const.
#pragma once

#include <cstdint>
#include <ostream>
#include <stdexcept>

// "enum class" = scoped enum: you must write Side::Buy, and it does not
// silently convert to int (Java enums behave the same way).
enum class Side { Buy, Sell };

class Order {
public:
    // Rejects non-positive price or quantity (Java: IllegalArgumentException).
    Order(int64_t id, Side side, int64_t price, int64_t quantity, int64_t sequence)
        : id_(id), side_(side), price_(price), quantity_(quantity), sequence_(sequence) {
        if (price <= 0 || quantity <= 0) {
            throw std::invalid_argument("price and quantity must be positive");
        }
    }

    // "const" after () = this method does not change the object.
    int64_t id() const { return id_; }
    Side side() const { return side_; }
    int64_t price() const { return price_; }
    int64_t quantity() const { return quantity_; }
    int64_t sequence() const { return sequence_; }

    // Called when part (or all) of this order is filled.
    // amount must be > 0 and <= remaining quantity.
    void reduceQuantity(int64_t amount) {
        if (amount <= 0 || amount > quantity_) {
            throw std::invalid_argument("invalid amount");
        }
        quantity_ -= amount;
    }

private:
    const int64_t id_;        // unique id
    const Side side_;         // Buy (bid) or Sell (ask)
    const int64_t price_;     // limit price in cents
    int64_t quantity_;        // remaining (unfilled) quantity
    const int64_t sequence_;  // arrival order: smaller = earlier (time priority)
};

// C++ version of Java's toString(): lets us write  std::cout << order.
// "inline" is needed because this function is defined in a header.
inline std::ostream& operator<<(std::ostream& os, const Order& o) {
    os << (o.side() == Side::Buy ? "BUY" : "SELL") << " " << o.quantity()
       << " @ " << o.price() << " (id =" << o.id() << ")";
    return os;
}
