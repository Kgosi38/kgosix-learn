
package za.co.kgosix.learn.config;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SecurityTestController {

    @GetMapping("/api/security-test/organisations")
    public String getOrganisations() {
        return "Organisations accessible";
    }
}
