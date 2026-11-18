package com.boardinghousefinder.seed;

import com.boardinghousefinder.model.Role;

import java.util.List;

/** The DEMO accounts. Development only: every account uses the same demo password. Never use in production. */
public final class DemoAccounts {

    public static final String PASSWORD = "Demo123!";
    public static final String PRIMARY_ADMIN_KEY = "admin1";

    public record DemoAccount(String key, String label, String email, String fullName, String contactNumber, Role role) {
        /** Predictable login id, for example demo-student3. The primary admin keeps the id Firebase gave it. */
        public String uid() {
            return "demo-" + key;
        }
    }

    public static final List<DemoAccount> ALL = List.of(
            new DemoAccount("admin1", "Admin Account", "admin@boardinghouse.com", "System Administrator (DEMO)", null, Role.ADMIN),
            new DemoAccount("admin2", "Admin Account 2", "admin2@boardinghouse.com", "Second Administrator (DEMO)", "09180000099", Role.ADMIN),
            new DemoAccount("landlord1", "Landlord Account 1", "landlord1@gmail.com", "Rosario Alcantara", "09180000001", Role.LANDLORD),
            new DemoAccount("landlord2", "Landlord Account 2", "landlord2@gmail.com", "Benjamin Cabrera", "09180000002", Role.LANDLORD),
            new DemoAccount("landlord3", "Landlord Account 3", "landlord3@gmail.com", "Teresita Dizon", "09180000003", Role.LANDLORD),
            new DemoAccount("landlord4", "Landlord Account 4", "landlord4@gmail.com", "Ernesto Flores", "09180000004", Role.LANDLORD),
            new DemoAccount("landlord5", "Landlord Account 5 (verification pending)", "landlord5@gmail.com", "Corazon Gutierrez", "09180000005", Role.LANDLORD),
            new DemoAccount("student1", "Student Account 1", "student1@gmail.com", "Maria Santos", "09170000101", Role.STUDENT),
            new DemoAccount("student2", "Student Account 2", "student2@gmail.com", "Juan Dela Cruz", "09170000102", Role.STUDENT),
            new DemoAccount("student3", "Student Account 3", "student3@gmail.com", "Ana Reyes", "09170000103", Role.STUDENT),
            new DemoAccount("student4", "Student Account 4", "student4@gmail.com", "Carlo Mendoza", "09170000104", Role.STUDENT),
            new DemoAccount("student5", "Student Account 5", "student5@gmail.com", "Bea Villanueva", "09170000105", Role.STUDENT),
            new DemoAccount("student6", "Student Account 6", "student6@gmail.com", "Paolo Garcia", "09170000106", Role.STUDENT),
            new DemoAccount("student7", "Student Account 7", "student7@gmail.com", "Liza Ramos", "09170000107", Role.STUDENT),
            new DemoAccount("student8", "Student Account 8", "student8@gmail.com", "Miguel Torres", "09170000108", Role.STUDENT),
            new DemoAccount("student9", "Student Account 9", "student9@gmail.com", "Katrina Lim", "09170000109", Role.STUDENT),
            new DemoAccount("student10", "Student Account 10", "student10@gmail.com", "Nico Fernandez", "09170000110", Role.STUDENT));

    private DemoAccounts() {
    }
}
