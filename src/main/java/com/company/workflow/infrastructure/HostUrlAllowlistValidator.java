package com.company.workflow.infrastructure;

import com.company.workflow.application.UrlAllowlistValidator;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class HostUrlAllowlistValidator implements UrlAllowlistValidator {

    private final List<String> allowedHosts;

    public HostUrlAllowlistValidator(@Value("${workflow.security.allowed-hosts:localhost,127.0.0.1}") List<String> allowedHosts) {
        this.allowedHosts = allowedHosts.stream()
                .map(String::trim)
                .filter(host -> !host.isBlank())
                .map(String::toLowerCase)
                .toList();
    }

    @Override
    public void validate(String url) {
        URI uri = URI.create(url);
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("Only http and https URLs are allowed");
        }
        if (host == null || allowedHosts.stream().noneMatch(allowed -> host.equalsIgnoreCase(allowed) || host.toLowerCase().endsWith("." + allowed))) {
            throw new IllegalArgumentException("URL host is not allowlisted: " + host);
        }
    }
}
