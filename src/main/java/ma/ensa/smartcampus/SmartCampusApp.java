package ma.ensa.smartcampus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;
import java.time.ZoneId;

@org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
public class SmartCampusApp {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].matches("[0-9]+")) args[0] = "--server.port=" + args[0];
        SpringApplication.run(SmartCampusApp.class, args);
    }

    @Bean
    Clock campusClock() {
        return Clock.system(ZoneId.of("Africa/Casablanca"));
    }
}
