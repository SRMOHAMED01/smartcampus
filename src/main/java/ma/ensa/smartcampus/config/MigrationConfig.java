package ma.ensa.smartcampus.config;

import liquibase.exception.LiquibaseException;
import liquibase.integration.spring.SpringLiquibase;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;

@Configuration
public class MigrationConfig {
    @Bean
    FlywayMigrationStrategy campusMigrations(ResourceLoader resources) {
        return flyway -> {
            flyway.migrate();
            SpringLiquibase changelog = new SpringLiquibase();
            changelog.setDataSource(flyway.getConfiguration().getDataSource());
            changelog.setChangeLog("classpath:db/changelog/db.changelog-master.xml");
            changelog.setResourceLoader(resources);
            try {
                changelog.afterPropertiesSet();
            } catch (LiquibaseException ex) {
                throw new IllegalStateException("Could not apply the campus changelog", ex);
            }
        };
    }
}
