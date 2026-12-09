package za.co.kgosix.learn.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import za.co.kgosix.learn.dto.PlatformDashboardResponse;
import za.co.kgosix.learn.service.PlatformDashboardService;

@RestController
@RequestMapping("/api/platform")
public class PlatformDashboardController {

    private final PlatformDashboardService dashboardService;

    public PlatformDashboardController(PlatformDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public PlatformDashboardResponse getDashboard() {
        return dashboardService.getDashboard();
    }
}
