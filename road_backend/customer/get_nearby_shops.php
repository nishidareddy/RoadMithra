<?php
require_once __DIR__ . '/../config/database.php';

// Get nearby shops by type within radius
if ($_SERVER['REQUEST_METHOD'] == 'GET' || $_SERVER['REQUEST_METHOD'] == 'POST') {
    $lat = isset($_REQUEST['latitude']) ? (double)$_REQUEST['latitude'] : 0;
    $lng = isset($_REQUEST['longitude']) ? (double)$_REQUEST['longitude'] : 0;
    $type = isset($_REQUEST['shop_type']) ? trim($_REQUEST['shop_type']) : '';
    $radius = isset($_REQUEST['radius']) ? (double)$_REQUEST['radius'] : 10; // default 10km

    if ($lat == 0 || $lng == 0) {
        sendResponse(false, "Location is required");
    }

    $query = "SELECT id, shop_name, owner_name, phone, shop_type, latitude, longitude, address, is_open, 
              (6371 * acos(cos(radians(?)) * cos(radians(latitude)) * cos(radians(longitude) - radians(?)) + sin(radians(?)) * sin(radians(latitude)))) AS distance 
              FROM shop_owners 
              WHERE is_approved = 1";
    
    $params = [$lat, $lng, $lat];
    $types = "ddd";
    
    if (!empty($type)) {
        $query .= " AND shop_type = ?";
        $params[] = $type;
        $types .= "s";
    }
    
    $query .= " HAVING distance <= ? ORDER BY distance ASC";
    $params[] = $radius;
    $types .= "d";

    $stmt = $conn->prepare($query);
    $stmt->bind_param($types, ...$params);
    $stmt->execute();
    $result = $stmt->get_result();

    $shops = [];
    while ($row = $result->fetch_assoc()) {
        $row['distance'] = round($row['distance'], 1);
        $shops[] = $row;
    }

    sendResponse(true, "Shops fetched", ["shops" => $shops, "count" => count($shops)]);
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
