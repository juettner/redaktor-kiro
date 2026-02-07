package com.pdfredaction.filter

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import spock.lang.Specification

/**
 * Unit tests for CorrelationIdFilter
 * Validates: Requirement 10.4 - Correlation IDs for request tracing
 */
class CorrelationIdFilterSpec extends Specification {
    
    CorrelationIdFilter filter
    HttpServletRequest request
    HttpServletResponse response
    FilterChain chain
    
    def setup() {
        filter = new CorrelationIdFilter()
        request = Mock(HttpServletRequest)
        response = Mock(HttpServletResponse)
        chain = Mock(FilterChain)
        
        // Clear MDC before each test
        MDC.clear()
    }
    
    def cleanup() {
        // Clear MDC after each test
        MDC.clear()
    }
    
    def "doFilter should generate correlation ID when not provided in request"() {
        given:
        request.getHeader("X-Correlation-ID") >> null
        request.getRequestURI() >> "/api/pdfs/upload"
        request.getMethod() >> "POST"
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        1 * response.setHeader("X-Correlation-ID", _ as String)
        1 * chain.doFilter(request, response)
    }
    
    def "doFilter should use existing correlation ID from request header"() {
        given:
        def existingCorrelationId = "test-correlation-id-123"
        request.getHeader("X-Correlation-ID") >> existingCorrelationId
        request.getRequestURI() >> "/api/pdfs/upload"
        request.getMethod() >> "POST"
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        1 * response.setHeader("X-Correlation-ID", existingCorrelationId)
        1 * chain.doFilter(request, response)
    }
    
    def "doFilter should add correlation ID to MDC"() {
        given:
        def correlationId = "test-correlation-id-456"
        request.getHeader("X-Correlation-ID") >> correlationId
        request.getRequestURI() >> "/api/pdfs/123"
        request.getMethod() >> "GET"
        
        String capturedCorrelationId = null
        String capturedUri = null
        String capturedMethod = null
        
        chain.doFilter(_, _) >> {
            // Capture MDC values during filter chain execution
            capturedCorrelationId = MDC.get("correlationId")
            capturedUri = MDC.get("requestUri")
            capturedMethod = MDC.get("httpMethod")
        }
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        capturedCorrelationId == correlationId
        capturedUri == "/api/pdfs/123"
        capturedMethod == "GET"
    }
    
    def "doFilter should clear MDC after request processing"() {
        given:
        request.getHeader("X-Correlation-ID") >> "test-id"
        request.getRequestURI() >> "/api/test"
        request.getMethod() >> "GET"
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        MDC.get("correlationId") == null
        MDC.get("requestUri") == null
        MDC.get("httpMethod") == null
    }
    
    def "doFilter should clear MDC even when exception occurs"() {
        given:
        request.getHeader("X-Correlation-ID") >> "test-id"
        request.getRequestURI() >> "/api/test"
        request.getMethod() >> "GET"
        chain.doFilter(_, _) >> { throw new RuntimeException("Test exception") }
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        thrown(RuntimeException)
        MDC.get("correlationId") == null
        MDC.get("requestUri") == null
        MDC.get("httpMethod") == null
    }
    
    def "doFilter should generate new correlation ID when header is empty"() {
        given:
        request.getHeader("X-Correlation-ID") >> ""
        request.getRequestURI() >> "/api/pdfs"
        request.getMethod() >> "POST"
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        1 * response.setHeader("X-Correlation-ID", { it != null && !it.isEmpty() })
        1 * chain.doFilter(request, response)
    }
    
    def "doFilter should generate new correlation ID when header is whitespace"() {
        given:
        request.getHeader("X-Correlation-ID") >> "   "
        request.getRequestURI() >> "/api/pdfs"
        request.getMethod() >> "POST"
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        1 * response.setHeader("X-Correlation-ID", { it != null && !it.trim().isEmpty() })
        1 * chain.doFilter(request, response)
    }
    
    def "doFilter should handle different HTTP methods"() {
        given:
        request.getHeader("X-Correlation-ID") >> "test-id"
        request.getRequestURI() >> uri
        request.getMethod() >> method
        
        String capturedMethod = null
        chain.doFilter(_, _) >> {
            capturedMethod = MDC.get("httpMethod")
        }
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        capturedMethod == method
        
        where:
        method   | uri
        "GET"    | "/api/pdfs/123"
        "POST"   | "/api/pdfs/upload"
        "PUT"    | "/api/pdfs/123"
        "DELETE" | "/api/pdfs/123"
        "PATCH"  | "/api/pdfs/123"
    }
    
    def "doFilter should handle different request URIs"() {
        given:
        request.getHeader("X-Correlation-ID") >> "test-id"
        request.getRequestURI() >> uri
        request.getMethod() >> "GET"
        
        String capturedUri = null
        chain.doFilter(_, _) >> {
            capturedUri = MDC.get("requestUri")
        }
        
        when:
        filter.doFilter(request, response, chain)
        
        then:
        capturedUri == uri
        
        where:
        uri << [
            "/api/pdfs/upload",
            "/api/pdfs/123",
            "/api/pdfs/123/redact",
            "/share/abc123",
            "/health"
        ]
    }
}
