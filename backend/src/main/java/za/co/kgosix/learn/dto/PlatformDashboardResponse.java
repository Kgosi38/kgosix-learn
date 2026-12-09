package za.co.kgosix.learn.dto;

public record PlatformDashboardResponse(
        long organisationCount,
        long userCount,
        long internshipCount,
        long activeInternshipCount,
        long pendingBusinessApplicationCount
) {
}
