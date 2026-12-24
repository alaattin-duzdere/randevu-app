package RandevuApp.support;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@TestConfiguration(proxyBeanMethods = false)
public class IntegrationTestConfig {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("randevu_test")
            .withUsername("test")
            .withPassword("test");

    static {
        POSTGRES.start();
    }

    @Bean(destroyMethod = "")
    @ServiceConnection
    public PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }

    @Bean
    public ApplicationRunner partialUniqueIndexInitializer(DataSource dataSource) {
        return args -> {
            Path indexDir = resolveManualIndexDirectory();
            if (indexDir == null) {
                return;
            }
            List<Path> sqlScripts;
            try (Stream<Path> paths = Files.list(indexDir)) {
                sqlScripts = paths
                        .filter(path -> path.toString().endsWith(".sql"))
                        .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                        .toList();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to list manual SQL index scripts in " + indexDir, e);
            }
            try (Connection connection = dataSource.getConnection()) {
                for (Path script : sqlScripts) {
                    ScriptUtils.executeSqlScript(connection, new FileSystemResource(script));
                }
            }
        };
    }

    private static Path resolveManualIndexDirectory() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        for (Path current = cwd; current != null; current = current.getParent()) {
            Path candidate = current.resolve("database").resolve("index");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    @Bean
    @Primary
    public MutableClock testClock() {
        return new MutableClock();
    }

    @Bean
    @Primary
    public RecordingMailSender recordingMailSender() {
        return new RecordingMailSender();
    }

    @Bean
    @Primary
    public StubGeocodingPort stubGeocodingPort() {
        return new StubGeocodingPort();
    }

    @Bean
    @Primary
    public InMemoryTokenBlacklistService inMemoryTokenBlacklistService() {
        return new InMemoryTokenBlacklistService();
    }

    @Bean
    public FakeSubscriptionBillingPort fakeSubscriptionBillingPort() {
        return new FakeSubscriptionBillingPort();
    }
}
