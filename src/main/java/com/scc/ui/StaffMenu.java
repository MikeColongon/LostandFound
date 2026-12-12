package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ItemDao;
import com.scc.model.Claim;
import com.scc.model.Item;
import com.scc.model.User;

import java.util.List;
import java.util.Scanner;

public class StaffMenu {
    private final ItemDao itemDao = new ItemDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final Scanner scanner;

    public StaffMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public void display(User staff) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n--------------------------------------");
            System.out.println("  STAFF DASHBOARD (" + staff.username() + ")");
            System.out.println("--------------------------------------");
            System.out.println("1. Add Lost / Found Item");
            System.out.println("2. View Reported Lost / Found Items");
            System.out.println("3. Update Item");
            System.out.println("4. Delete Item");
            System.out.println("5. Review Claim Reports");
            System.out.println("6. Logout");
            System.out.print("Choose an option (1-6): ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> handleAddItem(staff);
                case "2" -> handleViewItems();
                case "3" -> handleUpdateItem(staff);
                case "4" -> handleDeleteItem(staff);
                case "5" -> handleReviewClaims(staff);
                case "6" -> {
                    loggedIn = false;
                    activityLogDao.logAction(
                            staff.id(),
                            staff.username(),
                            "Authentication",
                            "User " + staff.username() + " (ID: " + staff.id() + ") logged out."
                    );
                    System.out.println("-> Logging out...");
                }
                default -> System.out.println("-> [ERROR] Invalid option.");
            }
        }
    }


    private int readIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("-> [ERROR] Please enter a valid numeric ID.");
            }
        }
    }

    private Item findItemById(List<Item> items, int itemId) {
        for (Item item : items) {
            if (item.id() == itemId) {
                return item;
            }
        }
        return null;
    }

    private Claim findClaimById(List<Claim> claims, int claimId) {
        for (Claim c : claims) {
            if (c.id() == claimId) {
                return c;
            }
        }
        return null;
    }

    private void printItemsTable(List<Item> items) {
        System.out.println("\n--- REPORTED LOST & FOUND ITEMS ---");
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

    private void printPreviewTable(String title, String idText, String name, String category, String description, String location, String status) {
        System.out.println("\n--- " + title + " ---");
        System.out.println("+-----+------------------+----------+----------------------+------------------+------------+");
        System.out.printf("| %-3s | %-16s | %-8s | %-20s | %-16s | %-10s |\n",
                "ID", "Item Name", "Category", "Description", "Location", "Status");
        System.out.println("+-----+------------------+----------+----------------------+------------------+------------+");
        System.out.printf("| %-3s | %-16s | %-8s | %-20s | %-16s | %-10s |\n",
                idText, name, category, description, location, status);
        System.out.println("+-----+------------------+----------+----------------------+------------------+------------+");
    }

    private String readConfirmation() {
        while (true) {
            System.out.println("\nSave changes?");
            System.out.println("1. Yes");
            System.out.println("2. Revise");
            System.out.println("3. Cancel");
            System.out.print("Choose an option (1-3): ");
            String action = scanner.nextLine().trim();
            if (action.equals("1") || action.equals("2") || action.equals("3")) {
                return action;
            }
            System.out.println("-> [ERROR] Invalid option. Enter 1 (Yes), 2 (Revise), or 3 (Cancel).");
        }
    }


    private void handleAddItem(User staff) {
        while (true) {
            System.out.println("\n--- ADD LOST / FOUND ITEM ---");
            System.out.print("Item Name: ");
            String name = scanner.nextLine().trim();

            System.out.print("Category (LOST / FOUND): ");
            String category = scanner.nextLine().trim().toUpperCase();
            if (!category.equals("LOST") && !category.equals("FOUND")) {
                System.out.println("-> [ERROR] Category must be LOST or FOUND.");
                continue;
            }

            System.out.print("Description: ");
            String description = scanner.nextLine().trim();

            System.out.print("Location: ");
            String location = scanner.nextLine().trim();

            printPreviewTable("NEW ITEM PREVIEW", "NEW", name, category, description, location, "UNCLAIMED");

            String confirm = readConfirmation();
            if (confirm.equals("1")) {
                if (itemDao.addItem(name, category, description, location, staff.id(), staff.username())) {
                    System.out.println("-> [SUCCESS] Item added.");
                }
                return;
            } else if (confirm.equals("2")) {
                System.out.println("-> Revising item details...");
            } else {
                System.out.println("-> Add item cancelled.");
                return;
            }
        }
    }


    private boolean handleViewItems() {
        List<Item> items = itemDao.getAllItems();
        if (items.isEmpty()) {
            System.out.println("\n--- REPORTED LOST & FOUND ITEMS ---");
            System.out.println("-> No items on the list. Returning to Staff Menu...");
            return false;
        }

        printItemsTable(items);
        return true;
    }


    private void handleUpdateItem(User staff) {
        List<Item> items = itemDao.getAllItems();
        if (items.isEmpty()) {
            System.out.println("\n--- REPORTED LOST & FOUND ITEMS ---");
            System.out.println("-> No items on the list. Returning to Staff Menu...");
            return;
        }

        printItemsTable(items);

        Item existingItem;
        while (true) {
            int inputId = readIntInput("Enter Item ID to update (or 0 to cancel): ");

            if (inputId == 0) {
                System.out.println("-> Operation cancelled.");
                return;
            }

            existingItem = findItemById(items, inputId);
            if (existingItem == null) {
                System.out.println("-> [ERROR] Item ID not found. Please enter again.");
                continue;
            }
            break;
        }

        int itemId = existingItem.id();
        String currentStatus = existingItem.status();

        while (true) {
            System.out.println("\n--- UPDATE ITEM #" + itemId + " ---");
            System.out.print("New Item Name: ");
            String name = scanner.nextLine().trim();

            System.out.print("New Category (LOST / FOUND): ");
            String category = scanner.nextLine().trim().toUpperCase();
            if (!category.equals("LOST") && !category.equals("FOUND")) {
                System.out.println("-> [ERROR] Category must be LOST or FOUND.");
                continue;
            }

            System.out.print("New Description: ");
            String description = scanner.nextLine().trim();

            System.out.print("New Location: ");
            String location = scanner.nextLine().trim();

            printPreviewTable("UPDATED ITEM PREVIEW", String.valueOf(itemId), name, category, description, location, currentStatus);

            String confirm = readConfirmation();
            if (confirm.equals("1")) {
                if (itemDao.updateItem(itemId, name, category, description, location, currentStatus, staff.id(), staff.username())) {
                    System.out.println("-> [SUCCESS] Item updated.");
                }
                return;
            } else if (confirm.equals("2")) {
                System.out.println("-> Revising updated details...");
            } else {
                System.out.println("-> Update cancelled.");
                return;
            }
        }
    }


    private void handleDeleteItem(User staff) {
        List<Item> items = itemDao.getAllItems();
        if (items.isEmpty()) {
            System.out.println("\n--- REPORTED LOST & FOUND ITEMS ---");
            System.out.println("-> No items on the list. Returning to Staff Menu...");
            return;
        }

        printItemsTable(items);

        while (true) {
            int itemId = readIntInput("Enter Item ID to delete (or 0 to cancel): ");

            if (itemId == 0) {
                System.out.println("-> Operation cancelled.");
                return;
            }

            Item item = findItemById(items, itemId);
            if (item == null) {
                System.out.println("-> [ERROR] Item ID not found. Please enter again.");
                continue;
            }

            if ("CLAIMED".equalsIgnoreCase(item.status())) {
                System.out.println("-> [ERROR] Item #" + itemId + " is already CLAIMED and cannot be deleted. Please enter another ID.");
                continue;
            }

            if (itemDao.deleteItem(itemId, staff.id(), staff.username())) {
                System.out.println("-> [SUCCESS] Item deleted.");
            }
            return;
        }
    }


    private void handleReviewClaims(User staff) {
        List<Claim> pendingClaims = itemDao.getPendingClaims();
        System.out.println("\n--- PENDING OWNERSHIP CLAIM REPORTS ---");
        if (pendingClaims.isEmpty()) {
            System.out.println("-> No pending claim reports. Returning to Staff Menu...");
            return;
        }

        System.out.println("+----------+---------+--------------------+---------------+----------------------+--------------------------+");
        System.out.printf("| %-8s | %-7s | %-18s | %-13s | %-20s | %-24s |\n",
                "Claim ID", "Item ID", "Claimant Name", "Contact", "Address", "Description of Ownership");
        System.out.println("+----------+---------+--------------------+---------------+----------------------+--------------------------+");
        for (Claim c : pendingClaims) {
            System.out.printf("| %-8d | %-7d | %-18s | %-13s | %-20s | %-24s |\n",
                    c.id(), c.itemId(), c.claimantName(), c.contactNumber(), c.address(), c.proofDetails());
        }
        System.out.println("+----------+---------+--------------------+---------------+----------------------+--------------------------+");

        int claimId;
        while (true) {
            claimId = readIntInput("Enter Claim ID to review (or 0 to cancel): ");

            if (claimId == 0) {
                System.out.println("-> Review cancelled.");
                return;
            }

            if (findClaimById(pendingClaims, claimId) == null) {
                System.out.println("-> [ERROR] Claim ID not found. Please enter again.");
                continue;
            }
            break;
        }

        while (true) {
            System.out.println("\n--- REVIEW CLAIM #" + claimId + " ---");
            System.out.println("1. Approve Claim (marks item as CLAIMED)");
            System.out.println("2. Reject Claim");
            System.out.println("3. Cancel");
            System.out.print("Choose an action (1-3): ");
            String decision = scanner.nextLine().trim();

            switch (decision) {
                case "1" -> {
                    if (itemDao.approveClaim(claimId, staff.id(), staff.username())) {
                        System.out.println("-> [SUCCESS] Claim #" + claimId + " approved and item marked CLAIMED.");
                    }
                    return;
                }
                case "2" -> {
                    if (itemDao.rejectClaim(claimId, staff.id(), staff.username())) {
                        System.out.println("-> [SUCCESS] Claim #" + claimId + " rejected.");
                    }
                    return;
                }
                case "3" -> {
                    System.out.println("-> Review cancelled.");
                    return;
                }
                default -> System.out.println("-> [ERROR] Invalid option. Please enter 1, 2, or 3.");
            }
        }
    }
}