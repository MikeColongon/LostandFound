package com.scc.dao;

import com.scc.model.Item;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ItemDao {
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public boolean registerItem(String itemName, String category, String description, String location, int userId, String username) {
        String sql = "INSERT INTO items (item_name, category, description, location, reported_by) VALUES (?, ?, ?, ?, ?)";
        boolean success = false;

        try (Connection conn = databaseconnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, itemName);
            pstmt.setString(2, category);
            pstmt.setString(3, description);
            pstmt.setString(4, location);
            pstmt.setInt(5, userId);

            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                success = true;
                System.out.println("-> [SUCCESS] Item reported successfully!");
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to register item: " + e.getMessage());
        }

        if (success) {
            activityLogDao.logAction(userId, username, "Core Business Process",
                    "Reported " + category.toLowerCase() + " item: " + itemName + " at " + location);
            return true;
        }
        return false;
    }

    public List<Item> getAllItems() {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT id, item_name, category, description, location, status, reported_by, timestamp FROM items ORDER BY timestamp DESC";

        try (Connection conn = databaseconnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                items.add(new Item(
                        rs.getInt("id"),
                        rs.getString("item_name"),
                        rs.getString("category"),
                        rs.getString("description"),
                        rs.getString("location"),
                        rs.getString("status"),
                        rs.getInt("reported_by"),
                        rs.getString("timestamp")
                ));
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to fetch items: " + e.getMessage());
        }
        return items;
    }

    public boolean updateItemStatus(int itemId, String newStatus, int staffId, String staffUsername) {
        String selectSql = "SELECT status FROM items WHERE id = ?";
        String updateSql = "UPDATE items SET status = ? WHERE id = ?";
        String oldStatus = null;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, itemId);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (rs.next()) {
                        oldStatus = rs.getString("status");
                    } else {
                        System.out.println("-> [ERROR] Item ID not found.");
                        return false;
                    }
                }
            }

            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setString(1, newStatus);
                updateStmt.setInt(2, itemId);
                int rows = updateStmt.executeUpdate();
                if (rows > 0) {
                    System.out.println("-> [SUCCESS] Item #" + itemId + " status updated to " + newStatus + ".");
                } else {
                    return false;
                }
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to update item status: " + e.getMessage());
            return false;
        }

        // Connection closed first so SQLite isn't locked while logging
        activityLogDao.logAction(staffId, staffUsername, "Lifecycle / State Change",
                "Updated Item #" + itemId + " status from " + oldStatus + " to " + newStatus);
        return true;
    }

    public boolean deleteItem(int itemId, int staffId, String staffUsername) {
        String sql = "DELETE FROM items WHERE id = ?";
        boolean deleted = false;

        try (Connection conn = databaseconnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, itemId);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("-> [SUCCESS] Item #" + itemId + " deleted.");
                deleted = true;
            } else {
                System.out.println("-> [ERROR] Item ID not found.");
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to delete item: " + e.getMessage());
        }

        if (deleted) {
            activityLogDao.logAction(staffId, staffUsername, "Lifecycle / State Change",
                    "Deleted Item #" + itemId);
            return true;
        }
        return false;
    }
}