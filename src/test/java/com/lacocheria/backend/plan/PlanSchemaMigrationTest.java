package com.lacocheria.backend.plan;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

class PlanSchemaMigrationTest {
    @Test
    void removesLegacyChoiceWithoutLosingExistingPlanDataAndCanRunAgain() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:plan-schema-migration")) {
            try (var statement = connection.createStatement()) {
                statement.execute("CREATE TABLE plan (id BIGINT PRIMARY KEY, name VARCHAR(255) NOT NULL, "
                        + "funeral_details VARCHAR(2000) NOT NULL, funeral_service VARCHAR(255) NOT NULL)");
                statement.execute("INSERT INTO plan VALUES (7, 'Plan existente', 'Servicio contratado', 'PARCELA')");
            }

            var migration = new ClassPathResource("schema.sql");
            ScriptUtils.executeSqlScript(connection, migration);
            ScriptUtils.executeSqlScript(connection, migration);

            try (var statement = connection.createStatement();
                 var rows = statement.executeQuery("SELECT * FROM plan WHERE id = 7")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getString("name")).isEqualTo("Plan existente");
                assertThat(rows.getString("funeral_details")).isEqualTo("Servicio contratado");
                assertThat(rows.getMetaData().getColumnCount()).isEqualTo(3);
                assertThat(rows.next()).isFalse();
            }
        }
    }

    @Test
    void migrationAlsoRunsOnAnEmptyDatabase() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:plan-schema-fresh")) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("schema.sql"));
        }
    }
}
