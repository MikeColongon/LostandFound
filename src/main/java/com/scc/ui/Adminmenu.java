package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.Userdao;
import com.scc.model.ActivityLog;
import com.scc.model.User;

import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class Adminmenu {

    private final Userdao userDao;
    private final Scanner scanner;
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public Adminmenu(Userdao userDao, Scanner scanner) {
        this.userDao = userDao;
        this.scanner = scanner;
    }

    public void display(User admin) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n--------------------------------------");
            System.out.println("  ADMIN DASHBOARD  ");
            System.out.println("--------------------------------------");
            System.out.println("1. View All Users");
            System.out.println("2. View Pending User Approvals");
            System.out.println("3. Approve User Registration");
            System.out.println("4. Add New User");
            System.out.println("5. Update User Role / Status");
            System.out.println("6. Delete User Account");
            System.out.println("7. View System Audit Logs");
            System.out.println("8. Logout");
            System.out.print("Choose an option (1-8): ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> viewAllUser();
                case "2" -> viewPendingUsers();
                case "3" -> approveUser();
                case "4" -> handleAddUser();
                case "5" -> updateUser(admin);
                case "6" -> handleDeleteUser(admin);
                case "7" -> viewSystemAuditLogs();
                case "8" -> {
                    loggedIn = false;

                    activityLogDao.logAction(
                            admin.id(),
                            admin.username(),
                            "Authentication",
                            "User " + admin.username() + " (ID: " + admin.id() + ") logged out."
                    );

                    System.out.println("-> Logging out...");
                }
                default -> System.out.println("-> [ERROR] Invalid option.");
            }
        }
    }


    private User findUserById(List<User> users, int userId) {
        for (User u : users) {
            if (u.id() == userId) {
                return u;
            }
        }
        return null;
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

    private void displayUserTable(List<User> users, String title) {
        System.out.println("\n--- " + title + " ---");
        if (users.isEmpty()) {
            System.out.println("-> No Records Found");
            return;
        }

        System.out.println("+-----+-----------------+------------+------------+");
        System.out.printf("| %-3s | %-15s | %-10s | %-10s |\n", "ID", "Username", "Role", "Status");
        System.out.println("+-----+-----------------+------------+------------+");
        for (User u : users) {
            System.out.printf("| %-3s | %-15s | %-10s | %-10s |\n",
                    u.id(), u.username(), u.roles(), u.status());
        }
        System.out.println("+-----+-----------------+------------+------------+");
    }


    private void viewAllUser() {
        displayUserTable(userDao.getAllUser(), "ALL REGISTERED USERS");
    }

    private void viewPendingUsers() {
        displayUserTable(userDao.getPendingUser(), "PENDING APPROVALS");
    }


    private void approveUser() {
        List<User> pendingUsers = userDao.getPendingUser();
        displayUserTable(pendingUsers, "PENDING APPROVALS");

        if (pendingUsers.isEmpty()) {
            return;
        }

        while (true) {
            int userId = readIntInput("Enter User ID to approve (or 0 to cancel): ");

            if (userId == 0) {
                System.out.println("-> Operation cancelled by the user.");
                return;
            }

            if (findUserById(pendingUsers, userId) == null) {
                System.out.println("-> [ERROR] User ID not found in pending list. Please enter again.");
                continue;
            }

            if (userDao.approveUser(userId)) {
                System.out.println("-> [SUCCESS] User successfully approved.");
            }
            return;
        }
    }



    private void updateUser(User currentAdmin) {
        List<User> users = userDao.getAllUser();
        displayUserTable(users, "SELECT USER TO UPDATE");

        if (users.isEmpty()) {
            return;
        }

        User target;
        while (true) {
            int userId = readIntInput("Enter User ID to update (or 0 to cancel): ");

            if (userId == 0) {
                System.out.println("-> Operation Cancelled");
                return;
            }

            target = findUserById(users, userId);
            if (target == null) {
                System.out.println("-> [ERROR] User ID not found. Please enter again.");
                continue;
            }
            break;
        }

        if (target.id() == currentAdmin.id()) {
            System.out.println(" -> [WARNING] Modifying current active Admin is restricted");
        }

        System.out.println("-> Selected: " + target);

        String newRole = readValidRole();
        if (newRole == null) {
            System.out.println("-> Operation Cancelled");
            return;
        }

        String newStatus = readValidStatus();
        if (newStatus == null) {
            System.out.println("-> Operation Cancelled");
            return;
        }

        userDao.updateUserAndStatus(target.id(), newRole, newStatus);
    }

    private String readValidRole() {
        while (true) {
            System.out.print("Enter Role (CLAIMANT/STAFF/ADMIN) [0 to cancel]: ");
            String role = scanner.nextLine().trim().toUpperCase(Locale.ROOT);
            if (role.equals("0") || role.equals("CANCEL")) {
                return null;
            }

            if (role.equals("CLAIMANT") || role.equals("STAFF") || role.equals("ADMIN")) {
                return role;
            }
            System.out.println(" -> [ERROR] Invalid Role.");
        }
    }

    private String readValidStatus() {
        while (true) {
            System.out.print("Enter Status (APPROVED / PENDING) [0 to cancel]: ");
            String status = scanner.nextLine().trim().toUpperCase(Locale.ROOT);
            if (status.equals("0") || status.equals("CANCEL")) {
                return null;
            }

            if (status.equals("APPROVED") || status.equals("PENDING")) {
                return status;
            }
            System.out.println(" -> [ERROR] Invalid status. Must be APPROVED or PENDING");
        }
    }



    private void viewSystemAuditLogs() {
        boolean back = false;
        while (!back) {
            System.out.println("\n----------------------------------------");
            System.out.println("SYSTEM AUDIT LOGS");
            System.out.println("----------------------------------------");
            System.out.println("1. View All System Logs");
            System.out.println("2. Filter Logs by User ID");
            System.out.println("3. Back to Admin Menu");
            System.out.print("Choose an option (1-3): ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> printLogsTable(activityLogDao.getAllLogs(), "ALL SYSTEM AUDIT LOGS");
                case "2" -> {
                    int userId = readIntInput("Enter User ID to filter: ");
                    printLogsTable(activityLogDao.getLogsByUserId(userId), "AUDIT LOGS FOR USER ID " + userId);
                }
                case "3" -> back = true;
                default -> System.out.println("-> Invalid choice. Try again.");
            }
        }
    }

    private void printLogsTable(List<ActivityLog> logs, String title) {
        System.out.println("\n--- " + title + " ---");
        if (logs.isEmpty()) {
            System.out.println("-> No activity logs found.");
            return;
        }

        System.out.println("------------------------------------------------------------------------------------------------------------------------");
        System.out.printf("%-5s | %-8s | %-18s | %-55s | %-20s%n", "ID", "User ID", "Action Type", "Description", "Timestamp");
        System.out.println("------------------------------------------------------------------------------------------------------------------------");

        for (ActivityLog log : logs) {
            System.out.printf("%-5d | %-8d | %-18s | %-55s | %-20s%n",
                    log.id(),
                    log.userId(),
                    log.actionType(),
                    log.description(),
                    log.timestamp()
            );
        }
        System.out.println("------------------------------------------------------------------------------------------------------------------------");
    }



    private void handleAddUser() {
        System.out.print("Enter new username: ");
        String newUsername = scanner.nextLine();
        System.out.print("Enter password: ");
        String newPassword = scanner.nextLine();
        System.out.print("Enter role (STAFF / ADMIN): ");
        String newRole = scanner.nextLine();

        switch (newRole) {
            case "STAFF":
                newRole = "Staff";
                break;
            case "ADMIN":
                newRole = "Admin";
                break;
            default:
                newRole = null;
        }

        if (newRole != null) {
            userDao.adminAddUser(newUsername, newPassword, newRole);
        } else {
            System.out.println("Invalid role selection");
        }
    }



    private void handleDeleteUser(User currentAdmin) {
        List<User> users = userDao.getAllUser();
        displayUserTable(users, "SELECT USER TO DELETE");

        if (users.isEmpty()) {
            return;
        }

        while (true) {
            int deleteId = readIntInput("Enter User ID to delete (or 0 to cancel): ");

            if (deleteId == 0) {
                System.out.println("-> Operation cancelled.");
                return;
            }

            if (findUserById(users, deleteId) == null) {
                System.out.println("-> [ERROR] User ID not found. Please enter again.");
                continue;
            }

            if (deleteId == currentAdmin.id()) {
                System.out.println("-> [ERROR] You cannot delete your own account while logged in. Please enter again.");
                continue;
            }

            userDao.deleteUser(deleteId);
            return;
        }
    }
}
