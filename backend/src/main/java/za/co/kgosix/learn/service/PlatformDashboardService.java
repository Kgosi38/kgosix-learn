package za.co.kgosix.learn.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.dto.PlatformDashboardResponse;
import za.co.kgosix.learn.enums.BusinessRegistrationStatus;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.repository.BusinessRegistrationRepository;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

@Service
public class PlatformDashboardService {

    private final OrganisationRepository organisationRepository;
    private final UserRepository userRepository;
    private final InternshipRepository internshipRepository;
    private final BusinessRegistrationRepository businessRegistrationRepository;

    public PlatformDashboardService(
            OrganisationRepository organisationRepository,
            UserRepository userRepository,
            InternshipRepository internshipRepository,
            BusinessRegistrationRepository businessRegistrationRepository
    ) {
        this.organisationRepository = organisationRepository;
        this.userRepository = userRepository;
        this.internshipRepository = internshipRepository;
        this.businessRegistrationRepository = businessRegistrationRepository;
    }

    @Transactional(readOnly = true)
    public PlatformDashboardResponse getDashboard() {
        long pendingApplications =
                businessRegistrationRepository.countByStatus(
                        BusinessRegistrationStatus.PENDING_VERIFICATION
                )
                + businessRegistrationRepository.countByStatus(
                        BusinessRegistrationStatus.PENDING_APPROVAL
                );

        return new PlatformDashboardResponse(
                organisationRepository.count(),
                userRepository.count(),
                internshipRepository.count(),
                internshipRepository.countByStatus(InternshipStatus.ACTIVE),
                pendingApplications
        );
    }
}
