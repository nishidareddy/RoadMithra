<?php
require_once __DIR__ . '/../config/database.php';

$action = isset($_REQUEST['action']) ? trim($_REQUEST['action']) : '';
$worker_id = isset($_REQUEST['worker_id']) ? (int)$_REQUEST['worker_id'] : 0;

if ($worker_id <= 0) {
    sendResponse(false, "Worker ID is required");
}

switch ($action) {
    // Get assigned jobs
    case 'get_jobs':
        $type = isset($_REQUEST['type']) ? trim($_REQUEST['type']) : 'all'; // pending, active, completed
        
        // Get worker type first
        $wStmt = $conn->prepare("SELECT type, shop_id FROM workers WHERE id = ?");
        $wStmt->bind_param("i", $worker_id);
        $wStmt->execute();
        $workerData = $wStmt->get_result()->fetch_assoc();
        $wStmt->close();
        
        if (!$workerData) {
            sendResponse(false, "Worker not found");
        }

        $jobs = [];
        if ($workerData['type'] == 'mechanic') {
            $query = "SELECT sb.*, c.name as customer_name, c.phone as customer_phone_db, s.name as service_name, so.shop_name FROM service_bookings sb JOIN customers c ON sb.customer_id = c.id LEFT JOIN services s ON sb.service_id = s.id JOIN shop_owners so ON sb.shop_id = so.id WHERE sb.worker_id = ?";
            if ($type == 'pending') $query .= " AND sb.status IN ('assigned')";
            else if ($type == 'active') $query .= " AND sb.status IN ('accepted', 'in_progress')";
            else if ($type == 'completed') $query .= " AND sb.status = 'completed'";
            $query .= " ORDER BY sb.booked_at DESC";
            
            $stmt = $conn->prepare($query);
            $stmt->bind_param("i", $worker_id);
            $stmt->execute();
            $result = $stmt->get_result();
            while ($row = $result->fetch_assoc()) {
                $row['job_type'] = 'booking';
                $jobs[] = $row;
            }
            $stmt->close();
        } else {
            // delivery worker
            $query = "SELECT o.*, c.name as customer_name, c.phone as customer_phone_db, so.shop_name FROM orders o JOIN customers c ON o.customer_id = c.id JOIN shop_owners so ON o.shop_id = so.id WHERE o.worker_id = ?";
            if ($type == 'pending') $query .= " AND o.status IN ('assigned')";
            else if ($type == 'active') $query .= " AND o.status IN ('out_for_delivery')";
            else if ($type == 'completed') $query .= " AND o.status = 'delivered'";
            $query .= " ORDER BY o.ordered_at DESC";
            
            $stmt = $conn->prepare($query);
            $stmt->bind_param("i", $worker_id);
            $stmt->execute();
            $result = $stmt->get_result();
            while ($row = $result->fetch_assoc()) {
                $row['job_type'] = 'delivery';
                // Get order items
                $itemStmt = $conn->prepare("SELECT oi.*, sp.name as part_name FROM order_items oi JOIN spare_parts sp ON oi.part_id = sp.id WHERE oi.order_id = ?");
                $itemStmt->bind_param("i", $row['id']);
                $itemStmt->execute();
                $items = [];
                $ir = $itemStmt->get_result();
                while ($item = $ir->fetch_assoc()) $items[] = $item;
                $row['items'] = $items;
                $jobs[] = $row;
                $itemStmt->close();
            }
            $stmt->close();
        }
        sendResponse(true, "Jobs fetched", ["jobs" => $jobs, "worker_type" => $workerData['type']]);
        break;

    // Accept a job
    case 'accept_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        
        if ($job_type == 'booking') {
            $stmt = $conn->prepare("UPDATE service_bookings SET status = 'accepted' WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET status = 'out_for_delivery' WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Job accepted");
        break;

    // Start job (in progress)
    case 'start_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $stmt = $conn->prepare("UPDATE service_bookings SET status = 'in_progress' WHERE id = ? AND worker_id = ?");
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Job started");
        break;

    // Complete a job
    case 'complete_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        
        if ($job_type == 'booking') {
            $stmt = $conn->prepare("UPDATE service_bookings SET status = 'completed', completed_at = NOW() WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET status = 'delivered', delivered_at = NOW() WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        
        // Mark worker as available again
        $avail = $conn->prepare("UPDATE workers SET is_available = 1 WHERE id = ?");
        $avail->bind_param("i", $worker_id);
        $avail->execute();
        $avail->close();
        
        sendResponse(true, "Job completed");
        break;

    // Decline a job
    case 'decline_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        
        if ($job_type == 'booking') {
            $stmt = $conn->prepare("UPDATE service_bookings SET worker_id = NULL, status = 'pending' WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET worker_id = NULL, status = 'confirmed' WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        
        $avail = $conn->prepare("UPDATE workers SET is_available = 1 WHERE id = ?");
        $avail->bind_param("i", $worker_id);
        $avail->execute();
        $avail->close();
        
        sendResponse(true, "Job declined");
        break;

    // Update worker location
    case 'update_location':
        $latitude = isset($_POST['latitude']) ? (double)$_POST['latitude'] : 0;
        $longitude = isset($_POST['longitude']) ? (double)$_POST['longitude'] : 0;
        $stmt = $conn->prepare("UPDATE workers SET latitude = ?, longitude = ? WHERE id = ?");
        $stmt->bind_param("ddi", $latitude, $longitude, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Location updated");
        break;

    // Toggle availability
    case 'toggle_availability':
        $is_available = isset($_POST['is_available']) ? (int)$_POST['is_available'] : 0;
        $stmt = $conn->prepare("UPDATE workers SET is_available = ? WHERE id = ?");
        $stmt->bind_param("ii", $is_available, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, $is_available ? "You are now online" : "You are now offline");
        break;

    // Get worker dashboard stats
    case 'get_dashboard':
        $today = date('Y-m-d');
        $wStmt = $conn->prepare("SELECT w.*, so.shop_name, so.shop_type FROM workers w JOIN shop_owners so ON w.shop_id = so.id WHERE w.id = ?");
        $wStmt->bind_param("i", $worker_id);
        $wStmt->execute();
        $data = [];
        $data['worker'] = $wStmt->get_result()->fetch_assoc();
        $wStmt->close();

        if ($data['worker']['type'] == 'mechanic') {
            $statsStmt = $conn->prepare("SELECT COUNT(*) as total, SUM(CASE WHEN status = 'completed' THEN 1 ELSE 0 END) as completed, SUM(CASE WHEN status IN ('assigned') THEN 1 ELSE 0 END) as pending, SUM(CASE WHEN status IN ('accepted','in_progress') THEN 1 ELSE 0 END) as active FROM service_bookings WHERE worker_id = ? AND DATE(booked_at) = ?");
        } else {
            $statsStmt = $conn->prepare("SELECT COUNT(*) as total, SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed, SUM(CASE WHEN status = 'assigned' THEN 1 ELSE 0 END) as pending, SUM(CASE WHEN status = 'out_for_delivery' THEN 1 ELSE 0 END) as active FROM orders WHERE worker_id = ? AND DATE(ordered_at) = ?");
        }
        $statsStmt->bind_param("is", $worker_id, $today);
        $statsStmt->execute();
        $stats = $statsStmt->get_result()->fetch_assoc();
        $data['today_total'] = (int)$stats['total'];
        $data['today_completed'] = (int)$stats['completed'];
        $data['pending_jobs'] = (int)$stats['pending'];
        $data['active_jobs'] = (int)$stats['active'];
        $statsStmt->close();

        sendResponse(true, "Dashboard data", $data);
        break;

    default:
        sendResponse(false, "Invalid action");
}
$conn->close();
?>
