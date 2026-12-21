package com.campus.erp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "campus")
public class CampusProperties {

    private final Jwt jwt = new Jwt();
    private final Admin admin = new Admin();
    private final Files files = new Files();
    private final Gateway gateway = new Gateway();
    private final Mail mail = new Mail();
    private String corsOrigins = "http://localhost:5174";
    private boolean requireSecureSecrets;

    public Jwt getJwt() {
        return jwt;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Files getFiles() {
        return files;
    }

    public Gateway getGateway() {
        return gateway;
    }

    public Mail getMail() {
        return mail;
    }

    public String getCorsOrigins() {
        return corsOrigins;
    }

    public void setCorsOrigins(String corsOrigins) {
        this.corsOrigins = corsOrigins;
    }

    public boolean isRequireSecureSecrets() {
        return requireSecureSecrets;
    }

    public void setRequireSecureSecrets(boolean requireSecureSecrets) {
        this.requireSecureSecrets = requireSecureSecrets;
    }

    public static class Jwt {
        private String secret;
        private int hours = 12;
        private int accessTokenMinutes = 30;
        private int refreshTokenDays = 14;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public int getHours() {
            return hours;
        }

        public void setHours(int hours) {
            this.hours = hours;
        }

        public int getAccessTokenMinutes() {
            return accessTokenMinutes;
        }

        public void setAccessTokenMinutes(int accessTokenMinutes) {
            this.accessTokenMinutes = accessTokenMinutes;
        }

        public int getRefreshTokenDays() {
            return refreshTokenDays;
        }

        public void setRefreshTokenDays(int refreshTokenDays) {
            this.refreshTokenDays = refreshTokenDays;
        }
    }

    public static class Admin {
        private String email;
        private String password;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class Files {
        private String directory = "./data/files";
        private long maxBytes = 10 * 1024 * 1024L;
        private String allowedExtensions = "pdf,png,jpg,jpeg,gif,webp,doc,docx,xls,xlsx,csv,txt";
        private String allowedContentTypes =
                "application/pdf,image/png,image/jpeg,image/gif,image/webp,"
                        + "application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,"
                        + "application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,"
                        + "text/csv,text/plain,application/csv";

        public String getDirectory() {
            return directory;
        }

        public void setDirectory(String directory) {
            this.directory = directory;
        }

        public long getMaxBytes() {
            return maxBytes;
        }

        public void setMaxBytes(long maxBytes) {
            this.maxBytes = maxBytes;
        }

        public String getAllowedExtensions() {
            return allowedExtensions;
        }

        public void setAllowedExtensions(String allowedExtensions) {
            this.allowedExtensions = allowedExtensions;
        }

        public String getAllowedContentTypes() {
            return allowedContentTypes;
        }

        public void setAllowedContentTypes(String allowedContentTypes) {
            this.allowedContentTypes = allowedContentTypes;
        }
    }

    public static class Gateway {
        public static final String DEFAULT_SECRET = "campus-erp-local-gateway-secret";

        private String secret = DEFAULT_SECRET;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }
    }

    public static class Mail {
        private boolean enabled;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
