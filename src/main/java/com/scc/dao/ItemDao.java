package com.scc.dao;

import com.scc.model.Claim;
import com.scc.model.Item;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ItemDao {
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public boolean addItem(String itemName, String category, String description, String location, int userId, String username) {
        String sql = "INSERT INTO items (item_name, category, description, location, reported_by) VALUES (?, ?, ?, ?, ?)";
        boolean added = false;

        try (Connection conn = databaseconnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, itemName);
            pstmt.setString(2, category);
            pstmt.setString(3, description);
            pstmt.setString(4, location);
            pstmt.setInt(5, userId);

            if (pstmt.executeUpdate() > 0) {
                added = true;
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to add item: " + e.getMessage());
        }

        if (added) {
            activityLogDao.logAction(userId, username, "Core Business Process",
                    "Reported " + category + " item: " + itemName + " at " + location);
            return true;
        }
        return false;
    }

    public List<Item> getAllItems() {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT id, item_name, category, description, location, status, reported_by, timestamp FROM items ORDER BY id ASC";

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

    public boolean updateItem(int itemId, String itemName, String category, String description, String location, String status, int userId, String username) {
        String selectSql = "SELECT status FROM items WHERE id = ?";
        String updateSql = "UPDATE items SET item_name = ?, category = ?, description = ?, location = ?, status = ? WHERE id = ?";
        String oldStatus = null;
        boolean updated = false;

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
                updateStmt.setString(1, itemName);
                updateStmt.setString(2, category);
                updateStmt.setString(3, description);
                updateStmt.setString(4, location);
                updateStmt.setString(5, status);
                updateStmt.setInt(6, itemId);

                if (updateStmt.executeUpdate() > 0) {
                    updated = true;
                }
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to update item: " + e.getMessage());
            return false;
        }

        if (updated) {
            activityLogDao.logAction(userId, username, "Lifecycle / State Change",
                    "Updated Item #" + itemId + " (" + itemName + ") - status: " + oldStatus + " -> " + status);
            return true;
        }
        return false;
    }

    public boolean deleteItem(int itemId, int userId, String username) {
        String selectSql = "SELECT item_name, status FROM items WHERE id = ?";
        String deleteSql = "DELETE FROM items WHERE id = ?";
        String itemName = null;
        boolean deleted = false;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, itemId);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("-> [ERROR] Item ID not found.");
                        return false;
                    }
                    itemName = rs.getString("item_name");
                    if ("CLAIMED".equalsIgnoreCase(rs.getString("status"))) {
                        System.out.println("-> [ERROR] Item #" + itemId + " is already CLAIMED and cannot be deleted.");
                        return false;
                    }
                }
            }

            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setInt(1, itemId);
                deleted = deleteStmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to delete item: " + e.getMessage());
            return false;
        }

        if (deleted) {
            activityLogDao.logAction(userId, username, "Lifecycle / State Change",
                    "Deleted Item #" + itemId + " (" + itemName + ")");
            return true;
        }
        return false;
    }

    public boolean claimItem(
            int itemId,
            int claimantId,
            String claimantUsername,
            String claimantName,
            String contactNumber,
            String address,
            String proofDetails
    ) {
        String selectSql = "SELECT item_name, status FROM items WHERE id = ?";
        String insertClaimSql = "INSERT INTO claimant (item_id, claimant_id, claimant_name, contact_number, address, proof_details, claim_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'PENDING')";
        String itemName = null;
        String currentItemStatus = null;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, itemId);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (rs.next()) {
                        itemName = rs.getString("item_name");
                        currentItemStatus = rs.getString("status");
                    } else {
                        System.out.println("-> [ERROR] Item ID not found.");
                        return false;
                    }
                }
            }

            if ("CLAIMED".equalsIgnoreCase(currentItemStatus)) {
                System.out.println("-> [ERROR] This item has already been claimed.");
                return false;
            }

            try (PreparedStatement claimStmt = conn.prepareStatement(insertClaimSql)) {
                claimStmt.setInt(1, itemId);
                claimStmt.setInt(2, claimantId);
                claimStmt.setString(3, claimantName);
                claimStmt.setString(4, contactNumber);
                claimStmt.setString(5, address);
                claimStmt.setString(6, proofDetails);
                claimStmt.executeUpdate();
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to submit claim report: " + e.getMessage());
            return false;
        }

        activityLogDao.logAction(claimantId, claimantUsername, "Core Business Process",
                "Submitted ownership claim report for Item #" + itemId + " (" + itemName + ") by " + claimantName + " [PENDING approval]");
        return true;
    }

    public List<Claim> getPendingClaims() {
        List<Claim> claims = new ArrayList<>();
        String sql = "SELECT id, item_id, claimant_id, claimant_name, contact_number, address, proof_details, claim_status, claimed_at "
                + "FROM claimant WHERE claim_status = 'PENDING' ORDER BY id ASC";

        try (Connection conn = databaseconnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                claims.add(new Claim(
                        rs.getInt("id"),
                        rs.getInt("item_id"),
                        rs.getInt("claimant_id"),
                        rs.getString("claimant_name"),
                        rs.getString("contact_number"),
                        rs.getString("address"),
                        rs.getString("proof_details"),
                        rs.getString("claim_status"),
                        rs.getString("claimed_at")
                ));
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to fetch pending claims: " + e.getMessage());
        }
        return claims;
    }

    public boolean approveClaim(int claimId, int staffId, String staffUsername) {
        String selectClaimSql = "SELECT item_id, claimant_name, claim_status FROM claimant WHERE id = ?";
        String selectItemSql = "SELECT item_name, status FROM items WHERE id = ?";
        String updateClaimSql = "UPDATE claimant SET claim_status = 'APPROVED' WHERE id = ?";
        String updateItemSql = "UPDATE items SET status = 'CLAIMED' WHERE id = ?";

        int itemId = -1;
        String claimantName = null;
        String claimStatus = null;
        String itemName = null;
        String oldItemStatus = null;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement claimStmt = conn.prepareStatement(selectClaimSql)) {
                claimStmt.setInt(1, claimId);
                try (ResultSet rs = claimStmt.executeQuery()) {
                    if (rs.next()) {
                        itemId = rs.getInt("item_id");
                        claimantName = rs.getString("claimant_name");
                        claimStatus = rs.getString("claim_status");
                    } else {
                        System.out.println("-> [ERROR] Claim ID not found.");
                        return false;
                    }
                }
            }

            if (!"PENDING".equalsIgnoreCase(claimStatus)) {
                System.out.println("-> [ERROR] This claim is already " + claimStatus + ".");
                return false;
            }

            try (PreparedStatement itemStmt = conn.prepareStatement(selectItemSql)) {
                itemStmt.setInt(1, itemId);
                try (ResultSet rs = itemStmt.executeQuery()) {
                    if (rs.next()) {
                        itemName = rs.getString("item_name");
                        oldItemStatus = rs.getString("status");
                    } else {
                        System.out.println("-> [ERROR] Associated item not found.");
                        return false;
                    }
                }
            }

            if ("CLAIMED".equalsIgnoreCase(oldItemStatus)) {
                System.out.println("-> [ERROR] Item #" + itemId + " has already been claimed.");
                return false;
            }

            try (PreparedStatement updClaim = conn.prepareStatement(updateClaimSql)) {
                updClaim.setInt(1, claimId);
                updClaim.executeUpdate();
            }

            try (PreparedStatement updItem = conn.prepareStatement(updateItemSql)) {
                updItem.setInt(1, itemId);
                updItem.executeUpdate();
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to approve claim: " + e.getMessage());
            return false;
        }

        activityLogDao.logAction(staffId, staffUsername, "Lifecycle / State Change",
                "Approved Claim #" + claimId + " (" + claimantName + ") for Item #" + itemId
                        + " (" + itemName + ") - item status: " + oldItemStatus + " -> CLAIMED");
        return true;
    }

    public boolean rejectClaim(int claimId, int staffId, String staffUsername) {
        String selectClaimSql = "SELECT item_id, claimant_name, claim_status FROM claimant WHERE id = ?";
        String updateClaimSql = "UPDATE claimant SET claim_status = 'REJECTED' WHERE id = ?";

        int itemId = -1;
        String claimantName = null;
        String claimStatus = null;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement claimStmt = conn.prepareStatement(selectClaimSql)) {
                claimStmt.setInt(1, claimId);
                try (ResultSet rs = claimStmt.executeQuery()) {
                    if (rs.next()) {
                        itemId = rs.getInt("item_id");
                        claimantName = rs.getString("claimant_name");
                        claimStatus = rs.getString("claim_status");
                    } else {
                        System.out.println("-> [ERROR] Claim ID not found.");
                        return false;
                    }
                }

            }

            if (!"PENDING".equalsIgnoreCase(claimStatus)) {
                System.out.println("-> [ERROR] This claim is already " + claimStatus + ".");
                return false;
            }

            try (PreparedStatement updClaim = conn.prepareStatement(updateClaimSql)) {
                updClaim.setInt(1, claimId);
                updClaim.executeUpdate();
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to reject claim: " + e.getMessage());
            return false;
        }

        activityLogDao.logAction(staffId, staffUsername, "Lifecycle / State Change",
                "Rejected Claim #" + claimId + " (" + claimantName + ") for Item #" + itemId + " - item remains UNCLAIMED");
        return true;
    }



    public List<Claim> getClaimsByClaimant(int claimantId) {
        List<Claim> claims = new ArrayList<>();
        String sql = "SELECT id, item_id, claimant_id, claimant_name, contact_number, address, proof_details, claim_status, claimed_at "
                + "FROM claimant WHERE claimant_id = ? ORDER BY id ASC";

        try (Connection conn = databaseconnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, claimantId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    claims.add(new Claim(
                            rs.getInt("id"),
                            rs.getInt("item_id"),
                            rs.getInt("claimant_id"),
                            rs.getString("claimant_name"),
                            rs.getString("contact_number"),
                            rs.getString("address"),
                            rs.getString("proof_details"),
                            rs.getString("claim_status"),
                            rs.getString("claimed_at")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to fetch your claims: " + e.getMessage());
        }
        return claims;
    }


    public boolean updateClaim(int claimId, int claimantId, String claimantUsername,
                               String claimantName, String contactNumber, String address, String proofDetails) {
        String selectSql = "SELECT item_id, claim_status FROM claimant WHERE id = ? AND claimant_id = ?";
        String updateSql = "UPDATE claimant SET claimant_name = ?, contact_number = ?, address = ?, proof_details = ?, "
                + "claim_status = 'PENDING' WHERE id = ? AND claimant_id = ? AND claim_status <> 'APPROVED'";
        int itemId = -1;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, claimId);
                selectStmt.setInt(2, claimantId);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("-> [ERROR] Claim ID not found.");
                        return false;
                    }
                    itemId = rs.getInt("item_id");
                    if ("APPROVED".equalsIgnoreCase(rs.getString("claim_status"))) {
                        System.out.println("-> [ERROR] Claim #" + claimId + " is already APPROVED and cannot be updated.");
                        return false;
                    }
                }
            }

            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setString(1, claimantName);
                updateStmt.setString(2, contactNumber);
                updateStmt.setString(3, address);
                updateStmt.setString(4, proofDetails);
                updateStmt.setInt(5, claimId);
                updateStmt.setInt(6, claimantId);
                if (updateStmt.executeUpdate() == 0) {
                    System.out.println("-> [ERROR] Claim could not be updated.");
                    return false;
                }
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to update claim: " + e.getMessage());
            return false;
        }

        activityLogDao.logAction(claimantId, claimantUsername, "Lifecycle / State Change",
                "Updated Claim #" + claimId + " for Item #" + itemId + " [PENDING approval]");
        return true;
    }


    public boolean deleteClaim(int claimId, int claimantId, String claimantUsername) {
        String selectSql = "SELECT item_id, claim_status FROM claimant WHERE id = ? AND claimant_id = ?";
        String deleteSql = "DELETE FROM claimant WHERE id = ? AND claimant_id = ? AND claim_status <> 'APPROVED'";
        int itemId = -1;

        try (Connection conn = databaseconnection.getConnection()) {
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setInt(1, claimId);
                selectStmt.setInt(2, claimantId);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("-> [ERROR] Claim ID not found.");
                        return false;
                    }
                    itemId = rs.getInt("item_id");
                    if ("APPROVED".equalsIgnoreCase(rs.getString("claim_status"))) {
                        System.out.println("-> [ERROR] Claim #" + claimId + " is already APPROVED and cannot be deleted.");
                        return false;
                    }
                }
            }

            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setInt(1, claimId);
                deleteStmt.setInt(2, claimantId);
                if (deleteStmt.executeUpdate() == 0) {
                    System.out.println("-> [ERROR] Claim could not be deleted.");
                    return false;
                }
            }
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to delete claim: " + e.getMessage());
            return false;
        }

        activityLogDao.logAction(claimantId, claimantUsername, "Lifecycle / State Change",
                "Deleted Claim #" + claimId + " for Item #" + itemId);
        return true;
    }
}