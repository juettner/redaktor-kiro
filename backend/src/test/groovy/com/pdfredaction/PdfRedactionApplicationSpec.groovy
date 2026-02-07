package com.pdfredaction

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification

@SpringBootTest
@ActiveProfiles("test")
class PdfRedactionApplicationSpec extends Specification {
    
    @Autowired
    ApplicationContext context
    
    def "application context loads successfully"() {
        expect:
        context != null
    }
    
    def "main application class is present"() {
        expect:
        PdfRedactionApplication.class != null
    }
}
