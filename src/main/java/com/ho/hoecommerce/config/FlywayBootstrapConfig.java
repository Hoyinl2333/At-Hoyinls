package com.ho.hoecommerce.config;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.support.AbstractBeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
@ConditionalOnClass(Flyway.class)
@ConditionalOnProperty(prefix = "spring.flyway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class FlywayBootstrapConfig {

    @Bean
    @ConditionalOnMissingBean(Flyway.class)
    public Flyway flyway(DataSource dataSource, Environment environment) {
        String locations = environment.getProperty("spring.flyway.locations", "classpath:db/migration");
        boolean baselineOnMigrate = environment.getProperty("spring.flyway.baseline-on-migrate", Boolean.class, false);
        String baselineVersionValue = environment.getProperty("spring.flyway.baseline-version", "1");

        return Flyway.configure()
                .dataSource(dataSource)
                .locations(locations)
                .baselineOnMigrate(baselineOnMigrate)
                .baselineVersion(MigrationVersion.fromVersion(baselineVersionValue))
                .load();
    }

    @Bean(name = "flywayMigrator")
    public InitializingBean flywayMigrator(Flyway flyway) {
        return flyway::migrate;
    }

    @Bean
    public static BeanFactoryPostProcessor entityManagerFactoryDependsOnFlywayMigrator() {
        return (beanFactory) -> {
            if (!(beanFactory instanceof BeanDefinitionRegistry registry)) {
                return;
            }
            if (!registry.containsBeanDefinition("entityManagerFactory") || !registry.containsBeanDefinition("flywayMigrator")) {
                return;
            }

            var definition = registry.getBeanDefinition("entityManagerFactory");
            if (!(definition instanceof AbstractBeanDefinition abstractDefinition)) {
                return;
            }

            String[] existing = abstractDefinition.getDependsOn();
            if (existing == null || existing.length == 0) {
                abstractDefinition.setDependsOn(new String[]{"flywayMigrator"});
                return;
            }

            for (String dep : existing) {
                if ("flywayMigrator".equals(dep)) {
                    return;
                }
            }

            String[] updated = new String[existing.length + 1];
            System.arraycopy(existing, 0, updated, 0, existing.length);
            updated[existing.length] = "flywayMigrator";
            abstractDefinition.setDependsOn(updated);
        };
    }
}

