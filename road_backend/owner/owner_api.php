<?php
require_once __DIR__ . '/../config/database.php';

$action = isset($_REQUEST['action']) ? trim($_REQUEST['action']) : '';
$shop_id = isset($_REQUEST['shop_id']) ? (int)$_REQUEST['shop_id'] : 0;

if ($shop_id <= 0 && $action != 'get_dashboard') {
    sendResponse(false, "Shop ID is required");
}

switch ($action) {
    // ====== WORKERS MANAGEMENT ======
    case 'get_workers':
        $stmt = $conn->prepare("SELECT id, shop_id, name, worker_id, phone, type, is_available, latitude, longitude FROM workers WHERE shop_id = ?");
        $stmt->bind_param("i", $shop_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $workers = [];
        while ($row = $result->fetch_assoc()) {
            $workers[] = $row;
        }
        sendResponse(true, "Workers fetched", ["workers" => $workers]);
        break;

    case 'add_worker':
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
        $type = isset($_POST['type']) ? trim($_POST['type']) : 'mechanic';
        $password = isset($_POST['password']) ? trim($_POST['password']) : '';
        
        if (empty($name) || empty($phone) || empty($password)) {
            sendResponse(false, "Name, phone, and password are required");
        }
        // Generate worker_id
        $prefix = ($type == 'mechanic') ? 'MECH' : 'DEL';
        $worker_id_str = $prefix . str_pad(rand(1, 9999), 4, '0', STR_PAD_LEFT);
        
        $stmt = $conn->prepare("INSERT INTO workers (shop_id, name, worker_id, password, phone, type) VALUES (?, ?, ?, ?, ?, ?)");
        $stmt->bind_param("isssss", $shop_id, $name, $worker_id_str, $password, $phone, $type);
        if ($stmt->execute()) {
            sendResponse(true, "Worker added", ["worker_id" => $worker_id_str, "id" => $stmt->insert_id]);
        } else {
            sendResponse(false, "Failed to add worker: " . $stmt->error);
        }
        break;

    case 'update_worker':
        $worker_db_id = isset($_POST['worker_db_id']) ? (int)$_POST['worker_db_id'] : 0;
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
        $stmt = $conn->prepare("UPDATE workers SET name = ?, phone = ? WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ssii", $name, $phone, $worker_db_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Worker updated");
        break;

    case 'delete_worker':
        $worker_db_id = isset($_POST['worker_db_id']) ? (int)$_POST['worker_db_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM workers WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $worker_db_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Worker deleted");
        break;

    // ====== SERVICES MANAGEMENT ======
    case 'get_services':
        $stmt = $conn->prepare("SELECT * FROM services WHERE shop_id = ? ORDER BY name ASC");
        $stmt->bind_param("i", $shop_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $services = [];
        while ($row = $result->fetch_assoc()) {
            $services[] = $row;
        }
        sendResponse(true, "Services fetched", ["services" => $services]);
        break;

    case 'add_service':
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $category = isset($_POST['category']) ? trim($_POST['category']) : '';
        $stmt = $conn->prepare("INSERT INTO services (shop_id, name, description, price, category) VALUES (?, ?, ?, ?, ?)");
        $stmt->bind_param("issds", $shop_id, $name, $description, $price, $category);
        if ($stmt->execute()) {
            sendResponse(true, "Service added", ["service_id" => $stmt->insert_id]);
        } else {
            sendResponse(false, "Failed to add service");
        }
        break;

    case 'update_service':
        $service_id = isset($_POST['service_id']) ? (int)$_POST['service_id'] : 0;
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $is_available = isset($_POST['is_available']) ? (int)$_POST['is_available'] : 1;
        $stmt = $conn->prepare("UPDATE services SET name = ?, description = ?, price = ?, is_available = ? WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ssdiii", $name, $description, $price, $is_available, $service_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Service updated");
        break;

    case 'delete_service':
        $service_id = isset($_POST['service_id']) ? (int)$_POST['service_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM services WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $service_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Service deleted");
        break;

    // ====== INVENTORY MANAGEMENT ======
    case 'get_inventory':
        $filter = isset($_REQUEST['filter']) ? trim($_REQUEST['filter']) : 'all';
        $search = isset($_REQUEST['search']) ? trim($_REQUEST['search']) : '';
        $query = "SELECT * FROM spare_parts WHERE shop_id = ?";
        $params = [$shop_id];
        $types = "i";
        if ($filter == 'in_stock') {
            $query .= " AND quantity > 0";
        } else if ($filter == 'out_of_stock') {
            $query .= " AND quantity = 0";
        }
        if (!empty($search)) {
            $query .= " AND name LIKE ?";
            $params[] = "%" . $search . "%";
            $types .= "s";
        }
        $query .= " ORDER BY name ASC";
        $stmt = $conn->prepare($query);
        $stmt->bind_param($types, ...$params);
        $stmt->execute();
        $result = $stmt->get_result();
        $items = [];
        $in_stock = 0;
        $out_of_stock = 0;
        while ($row = $result->fetch_assoc()) {
            $items[] = $row;
            if ($row['quantity'] > 0) $in_stock++;
            else $out_of_stock++;
        }
        sendResponse(true, "Inventory fetched", [
            "items" => $items,
            "total" => count($items),
            "in_stock" => $in_stock,
            "out_of_stock" => $out_of_stock
        ]);
        break;

    case 'add_item':
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $quantity = isset($_POST['quantity']) ? (int)$_POST['quantity'] : 0;
        $category = isset($_POST['category']) ? trim($_POST['category']) : '';
        
        $image_url = '';
        if (isset($_FILES['image']) && $_FILES['image']['error'] == 0) {
            $upload_dir = __DIR__ . '/../uploads/products/';
            if (!is_dir($upload_dir)) mkdir($upload_dir, 0777, true);
            $filename = time() . '_' . basename($_FILES['image']['name']);
            if (move_uploaded_file($_FILES['image']['tmp_name'], $upload_dir . $filename)) {
                $image_url = 'uploads/products/' . $filename;
            }
        }
        $stmt = $conn->prepare("INSERT INTO spare_parts (shop_id, name, description, price, quantity, image_url, category) VALUES (?, ?, ?, ?, ?, ?, ?)");
        $stmt->bind_param("issdiss", $shop_id, $name, $description, $price, $quantity, $image_url, $category);
        if ($stmt->execute()) {
            sendResponse(true, "Item added", ["item_id" => $stmt->insert_id]);
        } else {
            sendResponse(false, "Failed to add item");
        }
        break;

    case 'update_item':
        $item_id = isset($_POST['item_id']) ? (int)$_POST['item_id'] : 0;
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $quantity = isset($_POST['quantity']) ? (int)$_POST['quantity'] : 0;
        $category = isset($_POST['category']) ? trim($_POST['category']) : '';
        $stmt = $conn->prepare("UPDATE spare_parts SET name = ?, description = ?, price = ?, quantity = ?, category = ? WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ssdisii", $name, $description, $price, $quantity, $category, $item_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Item updated");
        break;

    case 'delete_item':
        $item_id = isset($_POST['item_id']) ? (int)$_POST['item_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM spare_parts WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $item_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Item deleted");
        break;

    // ====== SHOP STATUS ======
    case 'toggle_shop':
        $is_open = isset($_POST['is_open']) ? (int)$_POST['is_open'] : 0;
        $stmt = $conn->prepare("UPDATE shop_owners SET is_open = ? WHERE id = ?");
        $stmt->bind_param("ii", $is_open, $shop_id);
        $stmt->execute();
        sendResponse(true, $is_open ? "Shop opened" : "Shop closed");
        break;

    // ====== BOOKINGS / ORDERS ======
    case 'get_bookings':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : '';
        $query = "SELECT sb.*, c.name as customer_name, c.phone as customer_phone_db, s.name as service_name FROM service_bookings sb JOIN customers c ON sb.customer_id = c.id LEFT JOIN services s ON sb.service_id = s.id WHERE sb.shop_id = ?";
        $params = [$shop_id];
        $types = "i";
        if (!empty($status)) {
            $query .= " AND sb.status = ?";
            $params[] = $status;
            $types .= "s";
        }
        $query .= " ORDER BY sb.booked_at DESC";
        $stmt = $conn->prepare($query);
        $stmt->bind_param($types, ...$params);
        $stmt->execute();
        $result = $stmt->get_result();
        $bookings = [];
        while ($row = $result->fetch_assoc()) {
            $bookings[] = $row;
        }
        sendResponse(true, "Bookings fetched", ["bookings" => $bookings]);
        break;

    case 'get_shop_orders':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : '';
        $query = "SELECT o.*, c.name as customer_name_db, c.phone as customer_phone_db FROM orders o JOIN customers c ON o.customer_id = c.id WHERE o.shop_id = ?";
        $params = [$shop_id];
        $types = "i";
        if (!empty($status)) {
            $query .= " AND o.status = ?";
            $params[] = $status;
            $types .= "s";
        }
        $query .= " ORDER BY o.ordered_at DESC";
        $stmt = $conn->prepare($query);
        $stmt->bind_param($types, ...$params);
        $stmt->execute();
        $result = $stmt->get_result();
        $orders = [];
        while ($row = $result->fetch_assoc()) {
            $itemStmt = $conn->prepare("SELECT oi.*, sp.name as part_name FROM order_items oi JOIN spare_parts sp ON oi.part_id = sp.id WHERE oi.order_id = ?");
            $itemStmt->bind_param("i", $row['id']);
            $itemStmt->execute();
            $items = [];
            $ir = $itemStmt->get_result();
            while ($item = $ir->fetch_assoc()) {
                $items[] = $item;
            }
            $row['items'] = $items;
            $row['items_count'] = count($items);
            $orders[] = $row;
            $itemStmt->close();
        }
        sendResponse(true, "Orders fetched", ["orders" => $orders]);
        break;

    case 'assign_worker':
        $booking_id = isset($_POST['booking_id']) ? (int)$_POST['booking_id'] : 0;
        $order_id = isset($_POST['order_id']) ? (int)$_POST['order_id'] : 0;
        $worker_id = isset($_POST['worker_id']) ? (int)$_POST['worker_id'] : 0;
        $assign_type = isset($_POST['assign_type']) ? trim($_POST['assign_type']) : 'booking';

        if ($worker_id <= 0) sendResponse(false, "Worker ID is required");

        if ($assign_type == 'booking' && $booking_id > 0) {
            $stmt = $conn->prepare("UPDATE service_bookings SET worker_id = ?, status = 'assigned' WHERE id = ? AND shop_id = ?");
            $stmt->bind_param("iii", $worker_id, $booking_id, $shop_id);
            $stmt->execute();
            // Mark worker as unavailable
            $wStmt = $conn->prepare("UPDATE workers SET is_available = 0 WHERE id = ?");
            $wStmt->bind_param("i", $worker_id);
            $wStmt->execute();
            $wStmt->close();
            sendResponse(true, "Worker assigned to booking");
        } else if ($assign_type == 'order' && $order_id > 0) {
            $stmt = $conn->prepare("UPDATE orders SET worker_id = ?, status = 'assigned' WHERE id = ? AND shop_id = ?");
            $stmt->bind_param("iii", $worker_id, $order_id, $shop_id);
            $stmt->execute();
            $wStmt = $conn->prepare("UPDATE workers SET is_available = 0 WHERE id = ?");
            $wStmt->bind_param("i", $worker_id);
            $wStmt->execute();
            $wStmt->close();
            sendResponse(true, "Worker assigned to order");
        } else {
            sendResponse(false, "Booking or Order ID is required");
        }
        break;

    // ====== DASHBOARD STATS ======
    case 'get_dashboard':
        $shop_id = isset($_REQUEST['shop_id']) ? (int)$_REQUEST['shop_id'] : 0;
        if ($shop_id <= 0) sendResponse(false, "Shop ID is required");

        $today = date('Y-m-d');
        $data = [];

        // Shop info
        $shopStmt = $conn->prepare("SELECT * FROM shop_owners WHERE id = ?");
        $shopStmt->bind_param("i", $shop_id);
        $shopStmt->execute();
        $data['shop'] = $shopStmt->get_result()->fetch_assoc();
        $shopStmt->close();

        // Today's orders count
        $orderStmt = $conn->prepare("SELECT COUNT(*) as count, COALESCE(SUM(total_amount), 0) as revenue FROM orders WHERE shop_id = ? AND DATE(ordered_at) = ?");
        $orderStmt->bind_param("is", $shop_id, $today);
        $orderStmt->execute();
        $orderData = $orderStmt->get_result()->fetch_assoc();
        $data['today_orders'] = (int)$orderData['count'];
        $data['today_revenue'] = (double)$orderData['revenue'];
        $orderStmt->close();

        // Today's bookings count
        $bookingStmt = $conn->prepare("SELECT COUNT(*) as count FROM service_bookings WHERE shop_id = ? AND DATE(booked_at) = ?");
        $bookingStmt->bind_param("is", $shop_id, $today);
        $bookingStmt->execute();
        $data['today_bookings'] = (int)$bookingStmt->get_result()->fetch_assoc()['count'];
        $bookingStmt->close();

        // Products count
        $prodStmt = $conn->prepare("SELECT COUNT(*) as count FROM spare_parts WHERE shop_id = ?");
        $prodStmt->bind_param("i", $shop_id);
        $prodStmt->execute();
        $data['total_products'] = (int)$prodStmt->get_result()->fetch_assoc()['count'];
        $prodStmt->close();

        // Workers count
        $workerStmt = $conn->prepare("SELECT COUNT(*) as total, SUM(is_available) as available FROM workers WHERE shop_id = ?");
        $workerStmt->bind_param("i", $shop_id);
        $workerStmt->execute();
        $wData = $workerStmt->get_result()->fetch_assoc();
        $data['total_workers'] = (int)$wData['total'];
        $data['available_workers'] = (int)$wData['available'];
        $workerStmt->close();

        sendResponse(true, "Dashboard data", $data);
        break;

    // ====== TRACK WORKER ======
    case 'track_worker':
        $worker_id = isset($_REQUEST['worker_id']) ? (int)$_REQUEST['worker_id'] : 0;
        $stmt = $conn->prepare("SELECT id, name, phone, latitude, longitude, is_available FROM workers WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $worker_id, $shop_id);
        $stmt->execute();
        $worker = $stmt->get_result()->fetch_assoc();
        if ($worker) {
            sendResponse(true, "Worker location", ["worker" => $worker]);
        } else {
            sendResponse(false, "Worker not found");
        }
        break;

    default:
        sendResponse(false, "Invalid action");
}
$conn->close();
?>
