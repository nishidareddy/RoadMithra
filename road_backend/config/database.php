<?php
// Start output buffering to catch any unplanned warnings/errors
ob_start();

// Disable HTML error display
ini_set('display_errors', 0);
error_reporting(E_ALL);

// Database Configuration
$host = "localhost";
$username = "root";
$password = "";
$database = "RoadMithra_db";

$conn = new mysqli($host, $username, $password, $database);

if ($conn->connect_error) {
    ob_end_clean(); // Clear any warnings before sending the error
    die(json_encode(["success" => false, "message" => "Database connection failed: " . $conn->connect_error]));
}

$conn->set_charset("utf8mb4");

// Helper function to send JSON response
function sendResponse($success, $message, $data = null) {
    $leaked_output = ob_get_clean(); // Capture any stray warnings
    
    header('Content-Type: application/json');
    $response = ["success" => $success, "message" => $message];
    if ($data !== null) {
        $response["data"] = $data;
    }
    
    // If there were warnings, add them to the response for debugging
    if (!empty($leaked_output)) {
        $response["debug_info"] = trim(strip_tags($leaked_output));
    }
    
    echo json_encode($response);
    exit;
}

// Helper to calculate distance
function calculateDistance($lat1, $lon1, $lat2, $lon2) {
    $earthRadius = 6371; // km
    $dLat = deg2rad($lat2 - $lat1);
    $dLon = deg2rad($lon1 - $lon2);
    $a = sin($dLat / 2) * sin($dLat / 2) +
         cos(deg2rad($lat1)) * cos(deg2rad($lat2)) *
         sin($dLon / 2) * sin($dLon / 2);
    $c = 2 * atan2(sqrt($a), sqrt(1 - $a));
    return $earthRadius * $c;
}
?>
