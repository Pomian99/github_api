package io.github.pomian99.github_repo.client;

import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class GithubErrorDecoderTest {

    private static final String METHOD_KEY = "GithubRepoClient#getRepo(String,String)";

    private final GithubErrorDecoder decoder = new GithubErrorDecoder();

    @ParameterizedTest
    @ValueSource(ints = {500, 503})
    void decode_temporaryServerError_returnsRetryableException(int status) {
        // given
        Response response = githubResponse(status);

        // when
        Exception result = decoder.decode(METHOD_KEY, response);

        // then
        RetryableException retryable = assertInstanceOf(RetryableException.class, result);
        assertEquals(status, retryable.status());
        assertNull(retryable.retryAfter());
        // The original exception stays as the cause, with GitHub's status and body.
        assertInstanceOf(FeignException.class, retryable.getCause());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 403, 404, 502})
    void decode_otherError_returnsNotRetryableException(int status) {
        // given
        Response response = githubResponse(status);

        // when
        Exception result = decoder.decode(METHOD_KEY, response);

        // then
        FeignException feignException = assertInstanceOf(FeignException.class, result);
        assertFalse(feignException instanceof RetryableException);
        assertEquals(status, feignException.status());
    }

    @Test
    void decode_notFound_returnsFeignNotFound() {
        // given
        Response response = githubResponse(404);

        // when
        Exception result = decoder.decode(METHOD_KEY, response);

        // then: GithubRepoService catches exactly this type and answers 404
        assertInstanceOf(FeignException.NotFound.class, result);
    }

    private static Response githubResponse(int status) {
        Request request = Request.create(
                Request.HttpMethod.GET,
                "https://api.github.com/repos/octocat/hello-world",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null
        );
        return Response.builder()
                .status(status)
                .request(request)
                .headers(Map.of())
                .build();
    }
}
