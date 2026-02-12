<?php
require_once __DIR__ . '/../config/database.php';

// Get customer's bookings and orders
if ($_SERVER['REQUEST_METHOD'] == 'GET' || $_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_REQUEST['customer_id']) ? (int)$_REQUEST['customer_id'] : 0;
    $type = isset($_REQUEST['type']) ? trim($_REQUEST['type']) : 'all'; // bookings, orders, all

    if ($customer_id <= 0) {
        sendResponse(false, "Customer ID is required");
    }

    $data = [];

    if ($type == 'bookings' || $type == 'all') {
        $stmt = $conn->prepare("SELECT sb.*, s.name as service_name, so.shop_name, so.phone as shop_phone, w.name as worker_name, w.phone as worker_phone, w.latitude as worker_lat, w.longitude as worker_lng FROM service_bookings sb LEFT JOIN services s ON sb.service_id = s.id JOIN shop_owners so ON sb.shop_id = so.id LEFT JOIN workers w ON sb.worker_id = w.id WHERE sb.customer_id = ? ORDER BY sb.booked_at DESC");
        $stmt->bind_param("i", $customer_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $bookings = [];
        while ($row = $result->fetch_assoc()) {
            $bookings[] = $row;
        }
        $data['bookings'] = $bookings;
        $stmt->close();
    }

    if ($type == 'orders' || $type == 'all') {
        $stmt = $conn->prepare("SELECT o.*, so.shop_name, so.phone as shop_phone, w.name as worker_name, w.phone as worker_phone, w.latitude as worker_lat, w.longitude as worker_lng FROM orders o JOIN shop_owners so ON o.shop_id = so.id LEFT JOIN workers w ON o.worker_id = w.id WHERE o.customer_id = ? ORDER BY o.ordered_at DESC");
        $stmt->bind_param("i", $customer_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $orders = [];
        while ($row = $result->fetch_assoc()) {
            // Get order items
            $itemStmt = $conn->prepare("SELECT oi.*, sp.name as part_name FROM order_items oi JOIN spare_parts sp ON oi.part_id = sp.id WHERE oi.order_id = ?");
            $itemStmt->bind_param("i", $row['id']);
            $itemStmt->execute();
            $itemResult = $itemStmt->get_result();
            $items = [];
            while ($item = $itemResult->fetch_assoc()) {
                $items[] = $item;
            }
            $row['items'] = $items;
            $row['items_count'] = count($items);
            $orders[] = $row;
            $itemStmt->close();
        }
        $data['orders'] = $orders;
        $stmt->close();
    }

    sendResponse(true, "Data fetched", $data);
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
