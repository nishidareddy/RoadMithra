<?php
require_once __DIR__ . '/../config/database.php';

// Book a mechanic service
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $shop_id = isset($_POST['shop_id']) ? (int)$_POST['shop_id'] : 0;
    $service_id = isset($_POST['service_id']) ? (int)$_POST['service_id'] : 0;
    $vehicle_type = isset($_POST['vehicle_type']) ? trim($_POST['vehicle_type']) : '2-wheeler';
    $issue_title = isset($_POST['issue_title']) ? trim($_POST['issue_title']) : '';
    $issue_description = isset($_POST['issue_description']) ? trim($_POST['issue_description']) : '';
    $customer_lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
    $customer_lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;
    $customer_address = isset($_POST['customer_address']) ? trim($_POST['customer_address']) : '';
    $customer_name = isset($_POST['customer_name']) ? trim($_POST['customer_name']) : '';
    $customer_phone = isset($_POST['customer_phone']) ? trim($_POST['customer_phone']) : '';
    $payment_method = isset($_POST['payment_method']) ? trim($_POST['payment_method']) : 'cod';

    if ($customer_id <= 0 || $shop_id <= 0) {
        sendResponse(false, "Customer ID and Shop ID are required");
    }

    // Handle image upload
    $issue_image = '';
    if (isset($_FILES['issue_image']) && $_FILES['issue_image']['error'] == 0) {
        $upload_dir = __DIR__ . '/../uploads/issues/';
        if (!is_dir($upload_dir)) {
            mkdir($upload_dir, 0777, true);
        }
        $filename = time() . '_' . basename($_FILES['issue_image']['name']);
        $target = $upload_dir . $filename;
        if (move_uploaded_file($_FILES['issue_image']['tmp_name'], $target)) {
            $issue_image = 'uploads/issues/' . $filename;
        }
    }

    // Get service price
    $amount = 0;
    if ($service_id > 0) {
        $priceStmt = $conn->prepare("SELECT price FROM services WHERE id = ?");
        $priceStmt->bind_param("i", $service_id);
        $priceStmt->execute();
        $priceResult = $priceStmt->get_result();
        if ($priceResult->num_rows > 0) {
            $amount = $priceResult->fetch_assoc()['price'];
        }
        $priceStmt->close();
    }

    $stmt = $conn->prepare("INSERT INTO service_bookings (customer_id, shop_id, service_id, vehicle_type, issue_title, issue_description, issue_image, customer_lat, customer_lng, customer_address, customer_name, customer_phone, payment_method, amount) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
    $stmt->bind_param("iiissssddsssd", $customer_id, $shop_id, $service_id, $vehicle_type, $issue_title, $issue_description, $issue_image, $customer_lat, $customer_lng, $customer_address, $customer_name, $customer_phone, $payment_method, $amount);

    if ($stmt->execute()) {
        $booking_id = $stmt->insert_id;
        sendResponse(true, "Service booked successfully", ["booking_id" => $booking_id]);
    } else {
        sendResponse(false, "Booking failed: " . $stmt->error);
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
