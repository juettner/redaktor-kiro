package com.pdfredaction.util

import spock.lang.Specification
import spock.lang.Unroll

/**
 * Unit tests for LogSanitizer utility class
 * Validates: Requirement 10.4 - Log sanitization
 */
class LogSanitizerSpec extends Specification {
    
    @Unroll
    def "sanitize should redact passwords from log message: #description"() {
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        result == expected
        !result.contains("secret123")
        
        where:
        description              | input                                    | expected
        "password with colon"    | "password: secret123"                   | "password=[REDACTED]"
        "password with equals"   | "password=secret123"                    | "password=[REDACTED]"
        "pwd abbreviation"       | "pwd: secret123"                        | "pwd=[REDACTED]"
        "passwd variant"         | "passwd=secret123"                      | "passwd=[REDACTED]"
        "quoted password"        | 'password: "secret123"'                 | 'password=[REDACTED]"'
        "JSON format"            | '{"password":"secret123"}'              | '{"password=[REDACTED]"}'
    }
    
    @Unroll
    def "sanitize should redact API keys from log message: #description"() {
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        result == expected
        !result.contains("AKIAIOSFODNN7EXAMPLE")
        
        where:
        description          | input                                        | expected
        "api_key"           | "api_key: AKIAIOSFODNN7EXAMPLE"             | "api_key=[REDACTED]"
        "apikey"            | "apikey=AKIAIOSFODNN7EXAMPLE"               | "apikey=[REDACTED]"
        "access_key"        | "access_key: AKIAIOSFODNN7EXAMPLE"          | "access_key=[REDACTED]"
        "secret_key"        | "secret_key=AKIAIOSFODNN7EXAMPLE"           | "secret_key=[REDACTED]"
        "api-key hyphen"    | "api-key: AKIAIOSFODNN7EXAMPLE"             | "api-key=[REDACTED]"
    }
    
    @Unroll
    def "sanitize should redact tokens from log message: #description"() {
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        result == expected
        !result.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
        
        where:
        description          | input                                                    | expected
        "token"             | "token: eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"          | "token=[REDACTED]"
        "bearer token"      | "bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"          | "bearer=[REDACTED]"
        "authorization"     | "authorization: eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"  | "authorization=[REDACTED]"
    }
    
    def "sanitize should redact credit card numbers"() {
        given:
        def input = "Credit card: 4532-1234-5678-9010"
        
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        result == "Credit card: [REDACTED]"
        !result.contains("4532")
    }
    
    def "sanitize should redact SSN numbers"() {
        given:
        def input = "SSN: 123-45-6789"
        
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        result == "SSN: [REDACTED]"
        !result.contains("123-45-6789")
    }
    
    def "sanitize should optionally mask email addresses"() {
        given:
        def input = "User email: user@example.com"
        
        when:
        def resultWithoutMask = LogSanitizer.sanitize(input, false)
        def resultWithMask = LogSanitizer.sanitize(input, true)
        
        then:
        resultWithoutMask.contains("user@example.com")
        !resultWithMask.contains("user@example.com")
        resultWithMask == "User email: [REDACTED]"
    }
    
    def "sanitize should handle null and empty strings"() {
        expect:
        LogSanitizer.sanitize(null) == null
        LogSanitizer.sanitize("") == ""
    }
    
    def "sanitize should handle messages with multiple sensitive data types"() {
        given:
        def input = "Login attempt: password=secret123, api_key=AKIATEST, token=jwt123"
        
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        !result.contains("secret123")
        !result.contains("AKIATEST")
        !result.contains("jwt123")
        result.contains("[REDACTED]")
    }
    
    def "mask should show only first and last characters"() {
        given:
        def value = "1234567890"
        
        when:
        def result = LogSanitizer.mask(value, 2)
        
        then:
        result.startsWith("12")
        result.endsWith("90")
        result.contains("*")
        result.length() <= value.length()
    }
    
    def "mask should return REDACTED for short values"() {
        given:
        def value = "abc"
        
        when:
        def result = LogSanitizer.mask(value, 2)
        
        then:
        result == "[REDACTED]"
    }
    
    def "mask should handle null values"() {
        expect:
        LogSanitizer.mask(null, 2) == "[REDACTED]"
    }
    
    def "sanitizeFileContent should return safe representation"() {
        given:
        def content = "PDF binary content".bytes
        
        when:
        def result = LogSanitizer.sanitizeFileContent(content)
        
        then:
        result.contains("Binary content")
        result.contains("${content.length} bytes")
        !result.contains("PDF")
    }
    
    def "sanitizeFileContent should handle null content"() {
        expect:
        LogSanitizer.sanitizeFileContent(null) == "null"
    }
    
    def "sanitizeException should sanitize exception messages"() {
        given:
        def exception = new RuntimeException("Error: password=secret123")
        
        when:
        def result = LogSanitizer.sanitizeException(exception)
        
        then:
        !result.contains("secret123")
        result.contains("[REDACTED]")
    }
    
    def "sanitizeException should handle null exception"() {
        expect:
        LogSanitizer.sanitizeException(null) == "null"
    }
    
    def "sanitizeException should handle exception with null message"() {
        given:
        def exception = new RuntimeException()
        
        when:
        def result = LogSanitizer.sanitizeException(exception)
        
        then:
        result == "RuntimeException"
    }
    
    def "sanitize should preserve non-sensitive data"() {
        given:
        def input = "User uploaded file: document.pdf, size: 1024 bytes, status: SUCCESS"
        
        when:
        def result = LogSanitizer.sanitize(input)
        
        then:
        result == input
        result.contains("document.pdf")
        result.contains("1024 bytes")
        result.contains("SUCCESS")
    }
}
