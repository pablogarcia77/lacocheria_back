package com.lacocheria.backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

class UserAccountSchemaMigrationTest {
    @Test
    void existingAccountsBecomeActiveWithoutLosingDataOrResettingLaterSuspensions() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:user-account-schema-migration")) {
            try (var statement = connection.createStatement()) {
                statement.execute("CREATE TABLE user_accounts (id BIGINT PRIMARY KEY, username VARCHAR(100) NOT NULL, "
                        + "password_hash VARCHAR(255) NOT NULL, role VARCHAR(32) NOT NULL)");
                statement.execute("INSERT INTO user_accounts VALUES (3, 'old-admin', 'stored-hash', 'ADMINISTRADOR')");
                statement.execute("INSERT INTO user_accounts VALUES (4, 'old-seller', 'other-hash', 'VENDEDOR')");
            }

            var migration = new ClassPathResource("schema.sql");
            ScriptUtils.executeSqlScript(connection, migration);
            try (var statement = connection.createStatement();
                    var rows = statement.executeQuery("SELECT id, username, password_hash, role, active "
                            + "FROM user_accounts ORDER BY id")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getLong("id")).isEqualTo(3);
                assertThat(rows.getString("username")).isEqualTo("old-admin");
                assertThat(rows.getString("password_hash")).isEqualTo("stored-hash");
                assertThat(rows.getString("role")).isEqualTo("ADMINISTRADOR");
                assertThat(rows.getBoolean("active")).isTrue();
                assertThat(rows.next()).isTrue();
                assertThat(rows.getLong("id")).isEqualTo(4);
                assertThat(rows.getBoolean("active")).isTrue();
                assertThat(rows.next()).isFalse();
            }

            try (var statement = connection.createStatement()) {
                statement.execute("UPDATE user_accounts SET active = FALSE WHERE id = 4");
            }
            ScriptUtils.executeSqlScript(connection, migration);
            try (var statement = connection.createStatement()) {
                statement.execute("INSERT INTO user_accounts (id, username, password_hash, role) "
                        + "VALUES (5, 'new-seller', 'new-hash', 'VENDEDOR')");
                try (var rows = statement.executeQuery("SELECT id, active FROM user_accounts ORDER BY id")) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getLong("id")).isEqualTo(3);
                    assertThat(rows.getBoolean("active")).isTrue();
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getLong("id")).isEqualTo(4);
                    assertThat(rows.getBoolean("active")).isFalse();
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getLong("id")).isEqualTo(5);
                    assertThat(rows.getBoolean("active")).isTrue();
                    assertThat(rows.next()).isFalse();
                }
            }
        }
    }
}
