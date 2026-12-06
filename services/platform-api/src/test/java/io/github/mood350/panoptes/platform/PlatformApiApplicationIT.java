package io.github.mood350.panoptes.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import io.github.mood350.panoptes.platform.support.PostgresTestDatabase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Démarre l'application complète contre un vrai PostgreSQL (Testcontainers ; Docker requis),
 * initialisé comme l'environnement Compose : migrations par le compte de migration, application
 * par le compte applicatif.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PlatformApiApplicationIT {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.register(registry);
    }

    @Autowired
    JdbcTemplate appJdbc;

    @LocalServerPort
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void livenessAndReadinessAreUpWithDatabase() throws Exception {
        assertThat(get("/actuator/health/liveness").body()).contains("\"UP\"");
        HttpResponse<String> ready = get("/actuator/health/readiness");
        assertThat(ready.statusCode()).isEqualTo(200);
        assertThat(ready.body()).isEqualTo("{\"status\":\"UP\"}");
    }

    @Test
    void migrationsRanWithMigratorAndApplicationUsesAppRole() {
        assertThat(appJdbc.queryForObject("SELECT current_user", String.class)).isEqualTo(PostgresTestDatabase.APP_USER);
        assertThat(PostgresTestDatabase.admin().queryForObject(
                "SELECT installed_by FROM panoptes.flyway_schema_history WHERE version = '1' AND success",
                String.class)).isEqualTo(PostgresTestDatabase.MIGRATOR_USER);
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() throws Exception {
        assertThat(get("/actuator/env").statusCode()).isEqualTo(404);
        assertThat(get("/actuator/configprops").statusCode()).isEqualTo(404);
    }

    @Test
    void unknownRouteUsesProblemFormat() throws Exception {
        HttpResponse<String> r = get("/does-not-exist");
        assertThat(r.statusCode()).isEqualTo(404);
        assertThat(r.body()).contains("\"code\":\"NOT_FOUND\"").contains("correlation_id");
        assertThat(r.headers().firstValue("X-Correlation-Id")).isPresent();
    }
}
