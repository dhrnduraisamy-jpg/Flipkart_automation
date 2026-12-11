package com.unbox.qa.support;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Properties;

public final class BrowserSettings {
    private final URI baseUrl;
    private final String browser;
    private final boolean headless;
    private final Duration timeout;
    private final URI remoteUrl;

    public BrowserSettings(URI baseUrl, String browser, boolean headless, Duration timeout, URI remoteUrl) {
        this.baseUrl = baseUrl;
        this.browser = browser;
        this.headless = headless;
        this.timeout = timeout;
        this.remoteUrl = remoteUrl;
    }

    public URI baseUrl() {
        return baseUrl;
    }

    public String browser() {
        return browser;
    }

    public boolean headless() {
        return headless;
    }

    public Duration timeout() {
        return timeout;
    }

    public URI remoteUrl() {
        return remoteUrl;
    }
    public static BrowserSettings load() throws IOException {
        Properties properties = new Properties();
        try (InputStream input = BrowserSettings.class.getResourceAsStream("/browser.properties")) {
            if (input == null) {
                throw new IOException("Missing browser.properties on the test classpath");
            }
            properties.load(input);
        }
        String headless = value(properties, "headless");
        if (!headless.equalsIgnoreCase("true") && !headless.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException("headless must be true or false: " + headless);
        }
        int seconds = Integer.parseInt(value(properties, "timeoutSeconds"));
        if (seconds <= 0) {
            throw new IllegalArgumentException("timeoutSeconds must be greater than zero");
        }
        String remote = value(properties, "remoteUrl");
        return new BrowserSettings(httpUri("baseUrl", value(properties, "baseUrl")),
                value(properties, "browser").toLowerCase(Locale.ROOT), Boolean.parseBoolean(headless),
                Duration.ofSeconds(seconds), remote.isEmpty() ? null : httpUri("remoteUrl", remote));
    }

    private static String value(Properties properties, String key) {
        String value = System.getProperty(key, properties.getProperty(key));
        if (value == null) {
            throw new IllegalArgumentException("Missing browser setting: " + key);
        }
        return value.strip();
    }

    private static URI httpUri(String key, String value) {
        URI uri = URI.create(value);
        if (uri.getHost() == null ||
                !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException(key + " must be an absolute HTTP(S) URL");
        }
        return uri;
    }
}
