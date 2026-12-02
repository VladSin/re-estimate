package by.restimate.works.application;

import by.restimate.common.api.PageResponse;
import by.restimate.projects.application.ProjectService;
import by.restimate.works.api.dto.WorkResponse;
import by.restimate.works.infrastructure.WorkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkService {

    private static final int MAX_PAGE_SIZE = 100;

    private final WorkRepository works;
    private final ProjectService projects;

    @Transactional(readOnly = true)
    public PageResponse<WorkResponse> list(UUID userId, UUID projectId, int page, int size) {
        projects.getOwned(projectId, userId);
        return PageResponse.from(
                works.findAllByProjectIdOrderByCreatedAtDesc(projectId,
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE))),
                WorkResponse::from);
    }
}
