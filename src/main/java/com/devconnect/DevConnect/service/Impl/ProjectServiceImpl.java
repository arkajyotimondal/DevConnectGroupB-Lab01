package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = findProjectOrThrow(projectId);
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'skill' must not be blank");
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Developer not found with id: " + developerId
            );
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        String title = requestDTO.getTitle().trim();
        Developer owner = resolveDeveloperOrThrow(requestDTO.getOwnerId(), "Owner developer");

        validateUniqueTitleForOwner(title, owner.getDeveloperId(), null);

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        applyMembers(project, requestDTO.getMembers());

        Project savedProject = projectRepository.save(project);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        String title = requestDTO.getTitle().trim();
        Developer owner = resolveDeveloperOrThrow(requestDTO.getOwnerId(), "Owner developer");

        validateUniqueTitleForOwner(title, owner.getDeveloperId(), projectId);

        existing.setTitle(title);
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        applyMembers(existing, requestDTO.getMembers());

        Project savedProject = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        String nextTitle = existing.getTitle();
        if (requestDTO.hasTitle()) {
            nextTitle = requireNonBlank(requestDTO.getTitle(), "title");
        }

        String nextDescription = existing.getDescription();
        if (requestDTO.hasDescription()) {
            nextDescription = requireNonBlank(requestDTO.getDescription(), "description");
        }

        ProjectStatus nextStatus = existing.getStatus();
        if (requestDTO.hasStatus()) {
            if (requestDTO.getStatus() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'status' cannot be null");
            }
            nextStatus = requestDTO.getStatus();
        }

        Developer nextOwner = existing.getOwner();
        if (requestDTO.hasOwnerId()) {
            if (requestDTO.getOwnerId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'ownerId' cannot be null");
            }
            nextOwner = resolveDeveloperOrThrow(requestDTO.getOwnerId(), "Owner developer");
        }

        if (requestDTO.hasMembers() && requestDTO.getMembers() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field 'members' cannot be null; pass an empty array [] to clear members"
            );
        }

        validateUniqueTitleForOwner(nextTitle, nextOwner.getDeveloperId(), projectId);

        existing.setTitle(nextTitle);
        existing.setDescription(nextDescription);
        existing.setStatus(nextStatus);
        existing.setOwner(nextOwner);
        if (requestDTO.hasMembers()) {
            applyMembers(existing, requestDTO.getMembers());
        }

        Project savedProject = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(savedProject);
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found with id: " + projectId
                ));
    }

    private Developer resolveDeveloperOrThrow(Long developerId, String label) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        label + " not found with id: " + developerId
                ));
    }

    private void validateUniqueTitleForOwner(String title, Long ownerId, Long excludedProjectId) {
        boolean conflict = excludedProjectId == null
                ? projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperId(title, ownerId)
                : projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                        title, ownerId, excludedProjectId);

        if (conflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner developer " + ownerId + " already has a project titled '" + title + "'"
            );
        }
    }

    /**
     * Reconciles the project's members collection in-place to preserve joinedAt for
     * retained members and prevent Hibernate insert-before-delete unique constraint collisions.
     */
    private void applyMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        Map<Long, MemberRole> requestedRolesByDevId = new LinkedHashMap<>();
        if (memberRequests != null) {
            for (ProjectMemberRequestDTO memberReq : memberRequests) {
                if (memberReq == null || memberReq.getDeveloperId() == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Each project member entry must include a non-null developerId"
                    );
                }
                Long devId = memberReq.getDeveloperId();
                if (requestedRolesByDevId.containsKey(devId)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Duplicate member developerId in request: " + devId
                    );
                }
                MemberRole role = memberReq.getMemberRole() != null
                        ? memberReq.getMemberRole()
                        : MemberRole.CONTRIBUTOR;
                requestedRolesByDevId.put(devId, role);
            }
        }

        Map<Long, Developer> resolvedDevelopers = requestedRolesByDevId.isEmpty()
                ? Map.of()
                : developerRepository.findAllById(requestedRolesByDevId.keySet())
                        .stream()
                        .collect(Collectors.toMap(Developer::getDeveloperId, Function.identity()));

        if (!requestedRolesByDevId.isEmpty()) {
            List<Long> missingDevIds = requestedRolesByDevId.keySet().stream()
                    .filter(id -> !resolvedDevelopers.containsKey(id))
                    .collect(Collectors.toList());
            if (!missingDevIds.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Member developer(s) not found for id(s): " + missingDevIds
                );
            }
        }

        Map<Long, ProjectMember> existingByDevId = new LinkedHashMap<>();
        Iterator<ProjectMember> iterator = project.getMembers().iterator();
        while (iterator.hasNext()) {
            ProjectMember existingMember = iterator.next();
            Long devId = existingMember.getDeveloper().getDeveloperId();
            if (!requestedRolesByDevId.containsKey(devId)) {
                iterator.remove();
            } else {
                existingByDevId.put(devId, existingMember);
            }
        }

        for (Map.Entry<Long, MemberRole> entry : requestedRolesByDevId.entrySet()) {
            Long devId = entry.getKey();
            MemberRole role = entry.getValue();
            ProjectMember existingMember = existingByDevId.get(devId);
            if (existingMember != null) {
                existingMember.setMemberRole(role);
            } else {
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(resolvedDevelopers.get(devId));
                newMember.setMemberRole(role);
                project.getMembers().add(newMember);
            }
        }
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field '" + fieldName + "' cannot be null or blank"
            );
        }
        return value.trim();
    }
}
