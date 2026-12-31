// Manual tests for the C++ Order, same cases as the start of src/Main.java.
//
// Build and run (from the cpp/ folder):
//   g++ -std=c++17 -Wall -Wextra -o orderbook main.cpp
//   ./orderbook
#include <iostream>
#include <stdexcept>

#include "Order.h"

int main() {
    // No "new": these objects live on the stack and are destroyed
    // automatically at the end of main (no garbage collector needed).
    Order buy(1, Side::Buy, 5025, 100, 1);
    Order sell(2, Side::Sell, 5000, 40, 2);
    std::cout << buy << "\n";   // BUY 100 @ 5025 (id =1)
    std::cout << sell << "\n";  // SELL 40 @ 5000 (id =2)

    // Quantity 0 must be rejected.
    try {
        Order bad(3, Side::Buy, 5025, 0, 3);
        std::cout << "ERROR: should have thrown\n";
    } catch (const std::invalid_argument& e) {
        std::cout << "OK, exception: " << e.what() << "\n";
    }

    // reduceQuantity: 100 - 40 = 60 left.
    buy.reduceQuantity(40);
    std::cout << buy << "\n";  // BUY 60 @ 5025 (id =1)

    // Reducing by more than what is left must be rejected.
    try {
        buy.reduceQuantity(61);
        std::cout << "ERROR: should have thrown\n";
    } catch (const std::invalid_argument& e) {
        std::cout << "OK, exception: " << e.what() << "\n";
    }
    return 0;
}
