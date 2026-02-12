<?php
require_once __DIR__ . '/../config/database.php';

// Place an order from cart
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $customer_lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
    $customer_lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;
    $customer_address = isset($_POST['customer_address']) ? trim($_POST['customer_address']) : '';
    $customer_name = isset($_POST['customer_name']) ? trim($_POST['customer_name']) : '';
    $customer_phone = isset($_POST['customer_phone']) ? trim($_POST['customer_phone']) : '';
    $payment_method = isset($_POST['payment_method']) ? trim($_POST['payment_method']) : 'cod';

    if ($customer_id <= 0) {
        sendResponse(false, "Customer ID is required");
    }

    // Get cart items grouped by shop
    $cart = $conn->prepare("SELECT c.*, sp.price, sp.name as part_name FROM cart c JOIN spare_parts sp ON c.part_id = sp.id WHERE c.customer_id = ?");
    $cart->bind_param("i", $customer_id);
    $cart->execute();
    $cartResult = $cart->get_result();

    if ($cartResult->num_rows == 0) {
        sendResponse(false, "Cart is empty");
    }

    // Group by shop
    $shopOrders = [];
    while ($item = $cartResult->fetch_assoc()) {
        $sid = $item['shop_id'];
        if (!isset($shopOrders[$sid])) {
            $shopOrders[$sid] = ['items' => [], 'total' => 0];
        }
        $shopOrders[$sid]['items'][] = $item;
        $shopOrders[$sid]['total'] += $item['price'] * $item['quantity'];
    }
    $cart->close();

    $order_ids = [];
    $conn->begin_transaction();
    try {
        foreach ($shopOrders as $shop_id => $orderData) {
            // Create order
            $stmt = $conn->prepare("INSERT INTO orders (customer_id, shop_id, total_amount, customer_lat, customer_lng, customer_address, customer_name, customer_phone, payment_method) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
            $stmt->bind_param("iidddssss", $customer_id, $shop_id, $orderData['total'], $customer_lat, $customer_lng, $customer_address, $customer_name, $customer_phone, $payment_method);
            $stmt->execute();
            $order_id = $stmt->insert_id;
            $order_ids[] = $order_id;
            $stmt->close();

            // Add order items
            foreach ($orderData['items'] as $item) {
                $itemStmt = $conn->prepare("INSERT INTO order_items (order_id, part_id, quantity, price) VALUES (?, ?, ?, ?)");
                $itemStmt->bind_param("iiid", $order_id, $item['part_id'], $item['quantity'], $item['price']);
                $itemStmt->execute();
                $itemStmt->close();

                // Update stock
                $stockStmt = $conn->prepare("UPDATE spare_parts SET quantity = quantity - ? WHERE id = ? AND quantity >= ?");
                $stockStmt->bind_param("iii", $item['quantity'], $item['part_id'], $item['quantity']);
                $stockStmt->execute();
                $stockStmt->close();
            }
        }

        // Clear cart
        $clearCart = $conn->prepare("DELETE FROM cart WHERE customer_id = ?");
        $clearCart->bind_param("i", $customer_id);
        $clearCart->execute();
        $clearCart->close();

        $conn->commit();
        sendResponse(true, "Order placed successfully", ["order_ids" => $order_ids]);
    } catch (Exception $e) {
        $conn->rollback();
        sendResponse(false, "Order failed: " . $e->getMessage());
    }
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
