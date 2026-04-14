package com.company.workflow.application;

import com.company.workflow.domain.ApiConfig;
import com.company.workflow.domain.ErrorHandlingConfig;
import com.company.workflow.domain.OutputConfig;
import com.company.workflow.domain.TaskScript;
import com.jayway.jsonpath.JsonPath;
import io.netty.channel.ChannelOption;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.RequestHeadersSpec;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;

@Service
public class WebClientApiCallerService implements ApiCallerService {

    private final WebClient.Builder webClientBuilder;
    private final ExpressionResolver expressionResolver;

    public WebClientApiCallerService(WebClient.Builder webClientBuilder, ExpressionResolver expressionResolver) {
        this.webClientBuilder = webClientBuilder;
        this.expressionResolver = expressionResolver;
    }

    @Override
    public Object call(TaskScript taskScript, Map<String, Object> context, Map<String, Object> trigger) {
        Objects.requireNonNull(taskScript, "taskScript must not be null");
        ApiConfig apiConfig = Objects.requireNonNull(taskScript.apiConfig(), "apiConfig must not be null");
        OutputConfig outputConfig = taskScript.outputConfig();

        WebClient webClient = configureClient(apiConfig);
        HttpMethod method = resolveMethod(apiConfig.method());
        String url = expressionResolver.resolveTemplate(apiConfig.url(), context, trigger);
        Map<String, String> headers = resolveHeaders(apiConfig.headers(), context, trigger);
        Map<String, Object> body = resolveArguments(taskScript.arguments(), context, trigger);

        Mono<String> responseMono = prepareRequest(webClient, method, url, headers, body)
                .retrieve()
                .bodyToMono(String.class)
                .transform(response -> applyRetry(response, taskScript.errorHandlingConfig()));

        try {
            String responseBody = responseMono.block();
            return extractOutput(responseBody, outputConfig);
        } catch (RuntimeException exception) {
            if (taskScript.errorHandlingConfig() != null && taskScript.errorHandlingConfig().continueOnError()) {
                return Map.of();
            }
            throw exception;
        }
    }

    private RequestHeadersSpec<?> prepareRequest(
            WebClient webClient,
            HttpMethod method,
            String url,
            Map<String, String> headers,
            Map<String, Object> body
    ) {
        if (method == HttpMethod.POST) {
            return webClient.post()
                    .uri(url)
                    .headers(httpHeaders -> headers.forEach(httpHeaders::set))
                    .bodyValue(body);
        }

        return webClient.get()
                .uri(url)
                .headers(httpHeaders -> headers.forEach(httpHeaders::set));
    }

    private WebClient configureClient(ApiConfig apiConfig) {
        WebClient.Builder builder = webClientBuilder.clone();
        HttpClient httpClient = HttpClient.create();

        if (apiConfig.connectTimeoutMs() != null) {
            httpClient = httpClient.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, apiConfig.connectTimeoutMs());
        }
        if (apiConfig.readTimeoutMs() != null) {
            httpClient = httpClient.responseTimeout(Duration.ofMillis(apiConfig.readTimeoutMs()));
        }

        return builder.clientConnector(new ReactorClientHttpConnector(httpClient)).build();
    }

    private Mono<String> applyRetry(Mono<String> response, ErrorHandlingConfig errorHandlingConfig) {
        if (!shouldRetry(errorHandlingConfig)) {
            return response;
        }

        Duration delay = Duration.ofMillis(errorHandlingConfig.retryDelayMs() == null ? 0L : errorHandlingConfig.retryDelayMs());
        return response.retryWhen(Retry.fixedDelay(errorHandlingConfig.maxRetries(), delay)
                .filter(this::isRetryable));
    }

    private boolean shouldRetry(ErrorHandlingConfig errorHandlingConfig) {
        return errorHandlingConfig != null
                && errorHandlingConfig.maxRetries() != null
                && errorHandlingConfig.maxRetries() > 0
                && (errorHandlingConfig.strategy() == null
                || "RETRY".equalsIgnoreCase(errorHandlingConfig.strategy()));
    }

    private boolean isRetryable(Throwable throwable) {
        return !(throwable instanceof IllegalArgumentException);
    }

    private HttpMethod resolveMethod(String method) {
        return switch (method == null ? "" : method.toUpperCase()) {
            case "GET" -> HttpMethod.GET;
            case "POST" -> HttpMethod.POST;
            default -> throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        };
    }

    private Map<String, String> resolveHeaders(Map<String, String> headers, Map<String, Object> context, Map<String, Object> trigger) {
        Map<String, String> resolved = new LinkedHashMap<>();
        if (headers == null) {
            return resolved;
        }
        headers.forEach((key, value) -> resolved.put(key, expressionResolver.resolveTemplate(value, context, trigger)));
        return resolved;
    }

    private Map<String, Object> resolveArguments(Map<String, Object> arguments, Map<String, Object> context, Map<String, Object> trigger) {
        Map<String, Object> resolved = new LinkedHashMap<>();
        if (arguments == null) {
            return resolved;
        }
        arguments.forEach((key, value) -> resolved.put(key, resolveValue(value, context, trigger)));
        return resolved;
    }

    private Object resolveValue(Object value, Map<String, Object> context, Map<String, Object> trigger) {
        if (value instanceof String stringValue) {
            return expressionResolver.resolveTemplate(stringValue, context, trigger);
        }
        if (value instanceof Map<?, ?> nestedMap) {
            Map<String, Object> resolved = new LinkedHashMap<>();
            nestedMap.forEach((key, nestedValue) -> resolved.put(String.valueOf(key), resolveValue(nestedValue, context, trigger)));
            return resolved;
        }
        return value;
    }

    private Object extractOutput(String responseBody, OutputConfig outputConfig) {
        if (responseBody == null || responseBody.isBlank()) {
            return Map.of();
        }
        if (outputConfig == null || outputConfig.jsonPath() == null || outputConfig.jsonPath().isBlank()) {
            return JsonPath.parse(responseBody).json();
        }
        try {
            return JsonPath.read(responseBody, outputConfig.jsonPath());
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Failed to extract response using JSONPath: " + outputConfig.jsonPath(), exception);
        }
    }
}
