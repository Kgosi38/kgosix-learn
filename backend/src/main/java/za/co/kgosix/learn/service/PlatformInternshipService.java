
package za.co.kgosix.learn.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.dto.PlatformInternshipResponse;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.repository.InternshipRepository;

@Service
public class PlatformInternshipService {

    private final InternshipRepository internshipRepository;

    public PlatformInternshipService(InternshipRepository internshipRepository) {
        this.internshipRepository = internshipRepository;
    }

    @Transactional(readOnly = true)
    public Page<PlatformInternshipResponse> getInternships(
            String search,
            InternshipStatus status,
            Pageable pageable
    ) {
        String normalisedSearch = search == null || search.isBlank()
                ? ""
                : search.trim();

        if (normalisedSearch.length() > 100) {
            normalisedSearch = normalisedSearch.substring(0, 100);
        }

        int pageNumber = Math.max(0, pageable.getPageNumber());
        int pageSize = Math.min(Math.max(1, pageable.getPageSize()), 100);

        Pageable safePageable = PageRequest.of(
                pageNumber,
                pageSize,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return internshipRepository.findPlatformInternships(
                status,
                normalisedSearch,
                safePageable
        );
    }
}
