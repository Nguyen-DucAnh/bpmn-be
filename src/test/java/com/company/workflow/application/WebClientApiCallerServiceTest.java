package com.company.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.company.workflow.domain.ApiConfig;
import com.company.workflow.domain.ErrorHandlingConfig;
import com.company.workflow.domain.OutputConfig;
import com.company.workflow.domain.TaskScript;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class WebClientApiCallerServiceTest {

    private SafeExpressionResolver expressionResolver;

    @BeforeEach
    void setUp() {
        expressionResolver = new SafeExpressionResolver();
    }

    @Test
    void executesGetAndExtractsJsonPath() {
        CapturingExchangeFunction exchangeFunction = new CapturingExchangeFunction(request -> Mono.just(jsonResponse("{" +
                "\"data\":{\"id\":\"ORD-1\"}}")));
        WebClientApiCallerService service = new WebClientApiCallerService(WebClient.builder().exchangeFunction(exchangeFunction), expressionResolver);

        Object result = service.call(
                new TaskScript(
                        "http",
                        "orderLookup",
                        Map.of(),
                        new ApiConfig("GET", "https://example.test/orders/${context.orderId}", Map.of("X-Trace", "${trigger.traceId}"), 1000, 1000),
                        new OutputConfig("order.id", "json", "$.data.id", true),
                        new ErrorHandlingConfig("RETRY", 0, 0L, false)
                ),
                Map.of("orderId", "ORD-1"),
                Map.of("traceId", "trace-123"));

        assertThat(result).isEqualTo("ORD-1");
        assertThat(exchangeFunction.lastRequest().url().toString()).isEqualTo("https://example.test/orders/ORD-1");
        assertThat(exchangeFunction.lastRequest().headers().getFirst("X-Trace")).isEqualTo("trace-123");
    }

    @Test
    void executesPostWithResolvedBody() {
        CapturingExchangeFunction exchangeFunction = new CapturingExchangeFunction(request -> Mono.just(jsonResponse("{" +
                "\"result\":\"ok\"}")));
        WebClientApiCallerService service = new WebClientApiCallerService(WebClient.builder().exchangeFunction(exchangeFunction), expressionResolver);

        Object result = service.call(
                new TaskScript(
                        "http",
                        "createOrder",
                        Map.of("customerId", "${context.customer.id}", "source", "${trigger.source}"),
                        new ApiConfig("POST", "https://example.test/orders", Map.of(HttpHeaders.AUTHORIZATION, "Bearer ${trigger.token}"), 1000, 1000),
                        new OutputConfig("api.result", "json", "$.result", true),
                        new ErrorHandlingConfig("RETRY", 0, 0L, false)
                ),
                Map.of("customer", Map.of("id", "CUST-9")),
                Map.of("source", "portal", "token", "abc"));

        assertThat(result).isEqualTo("ok");
        assertThat(exchangeFunction.lastRequest().method().name()).isEqualTo("POST");
        assertThat(exchangeFunction.lastRequest().headers().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer abc");
        assertThat(exchangeFunction.lastRequest().body()).isNotNull();
    }

    @Test
    void retriesFailedCallBeforeSucceeding() {
        AtomicInteger attempts = new AtomicInteger();
        CapturingExchangeFunction exchangeFunction = new CapturingExchangeFunction(request -> {
            if (attempts.getAndIncrement() == 0) {
                return Mono.error(new IllegalStateException("temporary failure"));
            }
            return Mono.just(jsonResponse("{" +
                    "\"status\":\"done\"}"));
        });
        WebClientApiCallerService service = new WebClientApiCallerService(WebClient.builder().exchangeFunction(exchangeFunction), expressionResolver);

        Object result = service.call(
                new TaskScript(
                        "http",
                        "retryableCall",
                        Map.of(),
                        new ApiConfig("GET", "https://example.test/retry", Map.of(), 1000, 1000),
                        new OutputConfig("status", "json", "$.status", true),
                        new ErrorHandlingConfig("RETRY", 1, 1L, false)
                ),
                Map.of(),
                Map.of());

        assertThat(result).isEqualTo("done");
        assertThat(attempts.get()).isEqualTo(2);
    }

    @Test
    void rejectsUnsupportedMethod() {
        WebClientApiCallerService service = new WebClientApiCallerService(WebClient.builder().exchangeFunction(request -> Mono.just(jsonResponse("{}"))), expressionResolver);

        assertThatThrownBy(() -> service.call(
                new TaskScript(
                        "http",
                        "invalid",
                        Map.of(),
                        new ApiConfig("PUT", "https://example.test", Map.of(), 1000, 1000),
                        new OutputConfig("target", "json", "$.value", true),
                        new ErrorHandlingConfig("RETRY", 0, 0L, false)
                ),
                Map.of(),
                Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported HTTP method");
    }

    private static ClientResponse jsonResponse(String body) {
        return ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build();
    }

    private record CapturingExchangeFunction(ExchangeFunction delegate) implements ExchangeFunction {

        private static final AtomicInteger IDS = new AtomicInteger();
        private static volatile ClientRequest lastRequest;

        @Override
        public Mono<ClientResponse> exchange(ClientRequest request) {
            lastRequest = request;
            return delegate.exchange(request);
        }

        ClientRequest lastRequest() {
            return lastRequest;
        }
    }
}
