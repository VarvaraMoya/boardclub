package ru.fa.boardclub;

import java.sql.*;
import java.util.UUID;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Uses the configured PostgreSQL server, isolating each test JVM from application data. */
final class PostgresTestSchema {
    private static final String URL = configured("CLUB_DB_URL", "jdbc:postgresql://127.0.0.1:5432/boardclub");
    private static final String USER = configured("CLUB_DB_USER", "boardclub");
    private static final String PASSWORD = configured("CLUB_DB_PASSWORD", "boardclub_local");
    static final String NAME = "club_test_" + UUID.randomUUID().toString().replace("-", "");
    private static boolean created;

    static synchronized void configure(DynamicPropertyRegistry properties) {
        if (!created) {
            execute("CREATE SCHEMA " + NAME);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> execute("DROP SCHEMA " + NAME + " CASCADE")));
            created = true;
        }
        properties.add("spring.datasource.url", () -> URL);
        properties.add("spring.datasource.username", () -> USER);
        properties.add("spring.datasource.password", () -> PASSWORD);
        properties.add("spring.datasource.hikari.schema", () -> NAME);
        properties.add("spring.jpa.properties.hibernate.default_schema", () -> NAME);
    }

    private static String configured(String name, String fallback) {
        return System.getenv().getOrDefault(name, fallback);
    }

    private static void execute(String sql) {
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("Для тестов требуется доступный PostgreSQL с правом создания схем.", e);
        }
    }
}
