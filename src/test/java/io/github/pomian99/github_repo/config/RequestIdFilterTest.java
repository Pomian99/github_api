package io.github.pomian99.github_repo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestIdFilterTest {

    RequestIdFilter filter = new RequestIdFilter();

    @Test
    void doFilter_anyRequest_putsSameIdInHeaderAndMdc() throws Exception {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> idSeenInChain = new AtomicReference<>();
        FilterChain chain = (request, ignored) -> idSeenInChain.set(MDC.get(RequestIdFilter.REQUEST_ID));

        // when
        filter.doFilter(request(), response, chain);

        // then
        String header = response.getHeader(RequestIdFilter.REQUEST_ID_HEADER);
        assertNotNull(header);
        assertEquals(8, header.length());
        assertEquals(header, idSeenInChain.get());
    }

    @Test
    void doFilter_requestFinished_removesIdFromMdc() throws Exception {
        // when
        filter.doFilter(request(), new MockHttpServletResponse(), (request, response) -> { });

        // then
        assertNull(MDC.get(RequestIdFilter.REQUEST_ID));
    }

    @Test
    void doFilter_chainThrows_stillRemovesIdFromMdc() {
        // given
        FilterChain chain = (request, response) -> {
            throw new ServletException("controller failed");
        };

        // when
        assertThrows(
                ServletException.class,
                () -> filter.doFilter(request(), new MockHttpServletResponse(), chain)
        );

        // then
        assertNull(MDC.get(RequestIdFilter.REQUEST_ID));
    }

    @Test
    void doFilter_twoRequests_getDifferentIds() throws Exception {
        // given
        MockHttpServletResponse first = new MockHttpServletResponse();
        MockHttpServletResponse second = new MockHttpServletResponse();

        // when
        filter.doFilter(request(), first, (request, response) -> { });
        filter.doFilter(request(), second, (request, response) -> { });

        // then
        assertNotEquals(
                first.getHeader(RequestIdFilter.REQUEST_ID_HEADER),
                second.getHeader(RequestIdFilter.REQUEST_ID_HEADER)
        );
    }

    private static MockHttpServletRequest request() {
        return new MockHttpServletRequest("GET", "/repositories/octocat/hello-world");
    }
}
