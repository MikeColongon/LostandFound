package com.scc.dao;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;

public class DatabaseInitializer {

    public static void initialize() {
        new Userdao();

        String createLogsTableSql = "CREATE TABLE IF NOT EXISTS activity_logs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "username TEXT NOT NULL, "
                + "action_type TEXT NOT NULL, "
                + "description TEXT NOT NULL, "
                + "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY (user_id) REFERENCES Users(id) ON DELETE CASCADE"
                + ");";

        String createItemsTableSql = "CREATE TABLE IF NOT EXISTS items ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "item_name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "description TEXT NOT NULL, "
                + "location TEXT NOT NULL, "
                + "status TEXT NOT NULL DEFAULT 'UNCLAIMED', "
                + "reported_by INTEGER NOT NULL, "
                + "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY (reported_by) REFERENCES Users(id) ON DELETE CASCADE"
                + ");";

        String createClaimantTableSql = "CREATE TABLE IF NOT EXISTS claimant ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "item_id INTEGER NOT NULL, "
                + "claimant_id INTEGER NOT NULL, "
                + "claimant_name TEXT NOT NULL, "
                + "contact_number TEXT NOT NULL, "
                + "address TEXT NOT NULL, "
                + "proof_details TEXT NOT NULL, "
                + "claim_status TEXT NOT NULL DEFAULT 'PENDING', "
                + "claimed_at DATETIME DEFAULT CURRENT_TIMESTAMP, "
                + "FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (claimant_id) REFERENCES Users(id) ON DELETE CASCADE"
                + ");";

        String ensureClaimStatusSql = "ALTER TABLE claimant ADD COLUMN claim_status TEXT NOT NULL DEFAULT 'PENDING'";
        try (Connection conn = databaseconnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(ensureClaimStatusSql);
            System.out.println("-> Added missing claim_status column to claimant table.");
        } catch (SQLException e) {

        }

        try (Connection conn = databaseconnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createLogsTableSql);
            stmt.execute(createItemsTableSql);
            stmt.execute(createClaimantTableSql);
            System.out.println("-> Database tables verified (activity_logs, items, claimant).");
        } catch (SQLException e) {
            System.err.println("-> [ERROR] Failed to initialize database tables: " + e.getMessage());
        }
    }
}