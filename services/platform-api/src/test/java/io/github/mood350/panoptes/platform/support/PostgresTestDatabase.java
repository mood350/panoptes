package io.github.mood350.panoptes.platform.support;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * PostgreSQL 18.7 réel (Testcontainers), initialisé par le <b>même script</b> que l'environnement
 * Compose ({@code infrastructure/database/init}) : compte de migration, compte applicatif, schéma.
 * L'application s'y connecte avec le compte applicatif, jamais avec le superutilisateur.
 * Données exclusivement synthétiques.
 */
public final class PostgresTestDatabase {

    public static final String DATABASE = "panoptes";
    public static final String ADMIN_USER = "panoptes_admin";
    public static final String ADMIN_PASSWORD = "test-only-admin";
    public static final String APP_USER = "panoptes_app";
    public static final String APP_PASSWORD = "test-only-app";
    public static final String MIGRATOR_USER = "panoptes_migrator";
    public static final String MIGRATOR_PASSWORD = "test-only-migrator";

    private static final Path INIT_SCRIPT = locateInitScript();

    @SuppressWarnings("resource") // conteneur partagé par toute la JVM de test, arrêté par Testcontainers
    public static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer("postgres:18.7-trixie")
            .withDatabaseName(DATABASE)
            .withUsername(ADMIN_USER)
            .withPassword(ADMIN_PASSWORD)
            .withEnv("PANOPTES_DB_APP_USER", APP_USER)
            .withEnv("PANOPTES_DB_APP_PASSWORD", APP_PASSWORD)
            .withEnv("PANOPTES_DB_MIGRATOR_USER", MIGRATOR_USER)
            .withEnv("PANOPTES_DB_MIGRATOR_PASSWORD", MIGRATOR_PASSWORD)
            .withCopyFileToContainer(MountableFile.forHostPath(INIT_SCRIPT, 0755),
                    "/docker-entrypoint-initdb.d/" + INIT_SCRIPT.getFileName());

    static {
        CONTAINER.start();
    }

    private PostgresTestDatabase() {}

    /** Propriétés Spring : application en compte applicatif, Flyway en compte de migration. */
    public static void register(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.username", () -> APP_USER);
        registry.add("spring.datasource.password", () -> APP_PASSWORD);
        registry.add("spring.flyway.user", () -> MIGRATOR_USER);
        registry.add("spring.flyway.password", () -> MIGRATOR_PASSWORD);
        registry.add("spring.flyway.placeholders.appRole", () -> APP_USER);
    }

    /** Superutilisateur : préparation et vérification des données de test (contourne la RLS). */
    public static JdbcTemplate admin() {
        return new JdbcTemplate(dataSource(CONTAINER.getJdbcUrl(), ADMIN_USER, ADMIN_PASSWORD));
    }

    public static DataSource dataSource(String url, String user, String password) {
        DriverManagerDataSource ds = new DriverManagerDataSource(url, user, password);
        ds.setSchema("panoptes");
        return ds;
    }

    /** URL JDBC d'une autre base du même serveur (bases jetables). */
    public static String jdbcUrl(String database) {
        return "jdbc:postgresql://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(5432) + "/" + database;
    }

    private static Path locateInitScript() {
        // Les tests tournent depuis services/platform-api (Maven) ; le script est à la racine du dépôt.
        Path script = Path.of("..", "..", "infrastructure", "database", "init", "01-create-roles.sh")
                .toAbsolutePath().normalize();
        if (!Files.isRegularFile(script)) {
            throw new IllegalStateException("Script d'initialisation introuvable : " + script);
        }
        return script;
    }
}
