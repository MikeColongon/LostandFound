package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ItemDao;
import com.scc.model.Item;
import com.scc.model.User;

import java.util.List;
import java.util.Scanner;

public class ClaimantMenu {
    private final ItemDao itemDao = new ItemDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final Scanner scanner;

    public ClaimantMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public void display(User claimant) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n--------------------------------------");
            System.out.println("  CLAIMANT DASHBOARD (" + claimant.username() + ")");
            System.out.println("--------------------------------------");
            System.out.println("1. View Lost and Found Items");
            System.out.println("2. Claim Item");
            System.out.println("3. Logout");
            System.out.print("Choose an option (1-3): ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> handleViewItems();
                case "2" -> handleClaimItem(claimant);
                case "3" -> {
                    loggedIn = false;
                    activityLogDao.logAction(
                            claimant.id(),
                            claimant.username(),
                            "Authentication",
                            "User " + claimant.username() + " (ID: " + claimant.id() + ") logged out."
                    );
                    System.out.println("-> Logging out...");
                }
                default -> System.out.println("-> [ERROR] Invalid option.");
            }
        }
    }

    private void printItemsTable(List<Item> items) {
        System.out.println("\n--- LOST & FOUND ITEMS LIST ---");
        System.out.println("+-----+------------------+----------+----------------------+------------------+------------+");
        System.out.printf("| %-3s | %-16s | %-8s | %-20s | %-16s | %-10s |\n",
                "ID", "Item Name", "Category", "Description", "Location", "Status");
        System.out.println("+-----+------------------+----------+----------------------+------------------+------------+");
        for (Item item : items) {
            System.out.printf("| %-3s | %-16s | %-8s | %-20s | %-16s | %-10s |\n",
                    item.id(), item.itemName(), item.category(), item.description(), item.location(), item.status());
        }
        System.out.println("+-----+------------------+----------+----------------------+------------------+------------+");
    }

    private boolean handleViewItems() {
        List<Item> items = itemDao.getAllItems();
        if (items.isEmpty()) {
            System.out.println("\n--- LOST & FOUND ITEMS LIST ---");
            System.out.println("-> No items on the list. Returning to Claimant Menu...");
            return false;
        }

        printItemsTable(items);
        return true;
    }

    private void handleClaimItem(User claimant) {
        if (!handleViewItems()) {
            return;
        }

        System.out.print("Enter Item ID you own to claim (or 0 to cancel): ");
        int itemId;
        try {
            itemId = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("-> [ERROR] Please enter a valid numeric ID.");
            return;
        }

        if (itemId == 0) {
            System.out.println("-> Claim cancelled.");
            return;
        }


        System.out.println("\n--- CLAIMANT INFORMATION ---");
        System.out.print("Full Name: ");
        String claimantName = scanner.nextLine().trim();

        System.out.print("Contact Number: ");
        String contactNumber = scanner.nextLine().trim();

        System.out.print("Address: ");
        String address = scanner.nextLine().trim();

        System.out.print("Proof / Description of Ownership: ");
        String proofDetails = scanner.nextLine().trim();

        if (claimantName.isEmpty() || contactNumber.isEmpty() || address.isEmpty() || proofDetails.isEmpty()) {
            System.out.println("-> [ERROR] All claimant fields are required.");
            return;
        }

        if (itemDao.claimItem(itemId, claimant.id(), claimant.username(), claimantName, contactNumber, address, proofDetails)) {
            System.out.println("-> [SUCCESS] Ownership report submitted for Item #" + itemId + ". Status: PENDING staff approval.");
        }
    }
}