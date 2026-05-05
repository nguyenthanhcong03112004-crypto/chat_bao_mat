package backend.db;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;

public class InitDB {
    public static void main(String[] args) {
        try {
            System.out.println("Reading schema.sql...");
            String schema = new String(Files.readAllBytes(Paths.get("backend/db/schema.sql")));
            
            System.out.println("Connecting to database and initializing...");
            DatabaseManager.initializeDatabase(schema);
            
            System.out.println("Database initialized successfully!");
        } catch (Exception e) {
            System.err.println("Error initializing database: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
