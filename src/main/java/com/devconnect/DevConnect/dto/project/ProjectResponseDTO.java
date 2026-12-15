package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for Project single-object and list endpoints.
 * Represents owner and members via bounded summary DTOs with no recursive entity graphs.
 */
public class ProjectResponseDTO {

    private Long id;
    private String title;
    private String description;
    private ProjectStatus status;
    private DeveloperSummaryDTO owner;
    private List<ProjectMemberResponseDTO> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectResponseDTO() {
    }

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.id = project.getProjectId();
        dto.title = project.getTitle();
        dto.description = project.getDescription();
        dto.status = project.getStatus();
        dto.owner = DeveloperSummaryDTO.from(project.getOwner());

        if (project.getMembers() != null) {
            dto.members = project.getMembers()
                    .stream()
                    .map(ProjectMemberResponseDTO::from)
                    .sorted(Comparator.comparing(
                            ProjectMemberResponseDTO::getDeveloperId,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());
        } else {
            dto.members = List.of();
        }

        dto.createdAt = project.getCreatedAt();
        dto.updatedAt = project.getUpdatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public DeveloperSummaryDTO getOwner() {
        return owner;
    }

    public List<ProjectMemberResponseDTO> getMembers() {
        return members;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
