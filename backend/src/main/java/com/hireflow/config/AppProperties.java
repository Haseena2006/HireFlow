package com.hireflow.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed binding of the {@code app.*} configuration tree. */
@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String timezone = "UTC";
    private final Jwt jwt = new Jwt();
    private final Upload upload = new Upload();
    private final Cors cors = new Cors();
    private final Registration registration = new Registration();
    private final Admin admin = new Admin();
    private final Reminders reminders = new Reminders();

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "";
        private long expirationMinutes = 480;
    }

    @Getter
    @Setter
    public static class Upload {
        private String dir = "./uploads";
        private long maxSizeBytes = 5L * 1024 * 1024;
    }

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";
    }

    @Getter
    @Setter
    public static class Registration {
        private boolean autoApprove = false;
    }

    @Getter
    @Setter
    public static class Admin {
        private String email = "";
        private String password = "";
    }

    @Getter
    @Setter
    public static class Reminders {
        private int jobClosingDays = 3;
    }
}
