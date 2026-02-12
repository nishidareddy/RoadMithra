<?php
require_once __DIR__ . '/../config/database.php';

$action = isset($_REQUEST['action']) ? trim($_REQUEST['action']) : '';

switch ($action) {
    case 'get_owners':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : 'all';
        $query = "SELECT id, shop_name, owner_name, email, phone, shop_type, address, is_open, is_approved, created_at FROM shop_owners";
        if ($status == 'pending') {
            $query .= " WHERE is_approved = 0";
        } else if ($status == 'approved') {
            $query .= " WHERE is_approved = 1";
        }
        $query .= " ORDER BY created_at DESC";
        $result = $conn->query($query);
        $owners = [];
        while ($row = $result->fetch_assoc()) {
            $owners[] = $row;
        }
        sendResponse(true, "Owners fetched", ["owners" => $owners]);
        break;

    case 'approve_owner':
        $owner_id = isset($_POST['owner_id']) ? (int)$_POST['owner_id'] : 0;
        $stmt = $conn->prepare("UPDATE shop_owners SET is_approved = 1 WHERE id = ?");
        $stmt->bind_param("i", $owner_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Owner approved");
        break;

    case 'reject_owner':
        $owner_id = isset($_POST['owner_id']) ? (int)$_POST['owner_id'] : 0;
        $stmt = $conn->prepare("UPDATE shop_owners SET is_approved = 0 WHERE id = ?");
        $stmt->bind_param("i", $owner_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Owner rejected");
        break;

    case 'delete_owner':
        $owner_id = isset($_POST['owner_id']) ? (int)$_POST['owner_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM shop_owners WHERE id = ?");
        $stmt->bind_param("i", $owner_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Owner deleted");
        break;

    case 'get_stats':
        $data = [];
        $data['total_owners'] = (int)$conn->query("SELECT COUNT(*) as c FROM shop_owners")->fetch_assoc()['c'];
        $data['pending_approvals'] = (int)$conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE is_approved = 0")->fetch_assoc()['c'];
        $data['total_customers'] = (int)$conn->query("SELECT COUNT(*) as c FROM customers")->fetch_assoc()['c'];
        $data['total_orders'] = (int)$conn->query("SELECT COUNT(*) as c FROM orders")->fetch_assoc()['c'];
        $data['total_bookings'] = (int)$conn->query("SELECT COUNT(*) as c FROM service_bookings")->fetch_assoc()['c'];
        $data['mechanic_shops'] = (int)$conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE shop_type = 'mechanic' AND is_approved = 1")->fetch_assoc()['c'];
        $data['spare_parts_shops'] = (int)$conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE shop_type = 'spare_parts' AND is_approved = 1")->fetch_assoc()['c'];
        sendResponse(true, "Stats fetched", $data);
        break;

    default:
        sendResponse(false, "Invalid action");
}
$conn->close();
?>
