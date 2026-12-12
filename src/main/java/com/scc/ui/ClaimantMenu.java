package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ItemDao;
import com.scc.model.Claim;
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
            System.out.println("3. View My Claim Reports");
            System.out.println("4. Update My Claim Report");
            System.out.println("5. Delete My Claim Report");
            System.out.println("6. Logout");
            System.out.print("Choose an option (1-6): ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> handleViewItems();
                case "2" -> handleClaimItem(claimant);
                case "3" -> handleViewMyClaims(claimant);
                case "4" -> handleUpdateClaim(claimant);
                case "5" -> handleDeleteClaim(claimant);
                case "6" -> {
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

    private void printClaimsTable(List<Claim> claims) {
        System.out.println("\n--- MY CLAIM REPORTS ---");
        System.out.println("+----------+---------+--------------------+---------------+----------------------+--------------------------+------------+");
        System.out.printf("| %-8s | %-7s | %-18s | %-13s | %-20s | %-24s | %-10s |\n",
                "Claim ID", "Item ID", "Claimant Name", "Contact", "Address", "Proof", "Status");
        System.out.println("+----------+---------+--------------------+---------------+----------------------+--------------------------+------------+");
        for (Claim c : claims) {
            System.out.printf("| %-8d | %-7d | %-18s | %-13s | %-20s | %-24s | %-10s |\n",
                    c.id(), c.itemId(), c.claimantName(), c.contactNumber(), c.address(), c.proofDetails(), c.claimStatus());
        }
        System.out.println("+----------+---------+--------------------+---------------+----------------------+--------------------------+------------+");
    }


    private void handleViewItems() {
        List<Item> items = itemDao.getAllItems();
        if (items.isEmpty()) {
            System.out.println("\n--- LOST & FOUND ITEMS LIST ---");
            System.out.println("-> No items on the list. Returning to Claimant Menu...");
            return;
        }
        printItemsTable(items);
    }


    private void handleClaimItem(User claimant) {
        List<Item> items = itemDao.getAllItems();
        if (items.isEmpty()) {
            System.out.println("\n--- LOST & FOUND ITEMS LIST ---");
            System.out.println("-> No items on the list. Returning to Claimant Menu...");
            return;
        }

        printItemsTable(items);

        int itemId;
        while (true) {
            itemId = readIntInput("Enter Item ID you own to claim (or 0 to cancel): ");

            if (itemId == 0) {
                System.out.println("-> Claim cancelled.");
                return;
            }

            Item item = findItemById(items, itemId);
            if (item == null) {
                System.out.println("-> [ERROR] Item ID not found. Please enter again.");
                continue;
            }

            if ("CLAIMED".equalsIgnoreCase(item.status())) {
                System.out.println("-> [ERROR] Item #" + itemId + " has already been claimed. Please enter another ID.");
                continue;
            }
            break;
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


    private void handleViewMyClaims(User claimant) {
        List<Claim> claims = itemDao.getClaimsByClaimant(claimant.id());
        if (claims.isEmpty()) {
            System.out.println("\n--- MY CLAIM REPORTS ---");
            System.out.println("-> You have not submitted any claim reports. Returning to Claimant Menu...");
            return;
        }
        printClaimsTable(claims);
    }


    private void handleUpdateClaim(User claimant) {
        List<Claim> claims = itemDao.getClaimsByClaimant(claimant.id());
        if (claims.isEmpty()) {
            System.out.println("\n--- MY CLAIM REPORTS ---");
            System.out.println("-> You have not submitted any claim reports. Returning to Claimant Menu...");
            return;
        }

        printClaimsTable(claims);

        Claim existing;
        while (true) {
            int claimId = readIntInput("Enter Claim ID to update (or 0 to cancel): ");

            if (claimId == 0) {
                System.out.println("-> Update cancelled.");
                return;
            }

            existing = findClaimById(claims, claimId);
            if (existing == null) {
                System.out.println("-> [ERROR] Claim ID not found. Please enter again.");
                continue;
            }

            if ("APPROVED".equalsIgnoreCase(existing.claimStatus())) {
                System.out.println("-> [ERROR] Claim #" + claimId + " is already APPROVED and cannot be updated. Please enter another ID.");
                continue;
            }
            break;
        }

        System.out.println("\n--- UPDATE CLAIM #" + existing.id() + " (press Enter to keep current value) ---");

        System.out.print("Full Name [" + existing.claimantName() + "]: ");
        String claimantName = scanner.nextLine().trim();
        if (claimantName.isEmpty()) claimantName = existing.claimantName();

        System.out.print("Contact Number [" + existing.contactNumber() + "]: ");
        String contactNumber = scanner.nextLine().trim();
        if (contactNumber.isEmpty()) contactNumber = existing.contactNumber();

        System.out.print("Address [" + existing.address() + "]: ");
        String address = scanner.nextLine().trim();
        if (address.isEmpty()) address = existing.address();

        System.out.print("Proof / Description of Ownership [" + existing.proofDetails() + "]: ");
        String proofDetails = scanner.nextLine().trim();
        if (proofDetails.isEmpty()) proofDetails = existing.proofDetails();

        if (!confirm("Save changes to Claim #" + existing.id() + "?")) {
            System.out.println("-> Update cancelled.");
            return;
        }

        if (itemDao.updateClaim(existing.id(), claimant.id(), claimant.username(),
                claimantName, contactNumber, address, proofDetails)) {
            System.out.println("-> [SUCCESS] Claim #" + existing.id() + " updated. Status: PENDING staff approval.");
        }
    }



    private void handleDeleteClaim(User claimant) {
        List<Claim> claims = itemDao.getClaimsByClaimant(claimant.id());
        if (claims.isEmpty()) {
            System.out.println("\n--- MY CLAIM REPORTS ---");
            System.out.println("-> You have not submitted any claim reports. Returning to Claimant Menu...");
            return;
        }

        printClaimsTable(claims);

        while (true) {
            int claimId = readIntInput("Enter Claim ID to delete (or 0 to cancel): ");

            if (claimId == 0) {
                System.out.println("-> Delete cancelled.");
                return;
            }

            Claim claim = findClaimById(claims, claimId);
            if (claim == null) {
                System.out.println("-> [ERROR] Claim ID not found. Please enter again.");
                continue;
            }

            if ("APPROVED".equalsIgnoreCase(claim.claimStatus())) {
                System.out.println("-> [ERROR] Claim #" + claimId + " is already APPROVED and cannot be deleted. Please enter another ID.");
                continue;
            }

            if (!confirm("Are you sure you want to delete Claim #" + claimId + "?")) {
                System.out.println("-> Delete cancelled.");
                return;
            }

            if (itemDao.deleteClaim(claimId, claimant.id(), claimant.username())) {
                System.out.println("-> [SUCCESS] Claim #" + claimId + " deleted.");
            }
            return;
        }
    }

    private boolean confirm(String message) {
        while (true) {
            System.out.print(message + " (Y/N): ");
            String answer = scanner.nextLine().trim();
            if (answer.equalsIgnoreCase("Y")) return true;
            if (answer.equalsIgnoreCase("N")) return false;
            System.out.println("-> [ERROR] Please enter Y or N.");
        }
    }
}