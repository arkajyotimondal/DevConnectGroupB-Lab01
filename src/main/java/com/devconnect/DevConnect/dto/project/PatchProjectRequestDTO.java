package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request DTO for partial update of a Project via PATCH /api/v1/projects/{id}.
 *
 * Omitted fields remain unchanged. All scalar fields on Project (title, description,
 * status, ownerId) are non-nullable in the schema, so explicit null (or blank text)
 * is rejected with 400 Bad Request. For members, pass [] to clear members; explicit
 * null is rejected with 400 Bad Request.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Title must be between 2 and 150 characters")
    private String title;
    @JsonIgnore
    private boolean titleProvided;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;
    @JsonIgnore
    private boolean descriptionProvided;

    private ProjectStatus status;
    @JsonIgnore
    private boolean statusProvided;

    private Long ownerId;
    @JsonIgnore
    private boolean ownerIdProvided;

    @Valid
    private List<ProjectMemberRequestDTO> members;
    @JsonIgnore
    private boolean membersProvided;

    public PatchProjectRequestDTO() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titleProvided = true;
    }

    @JsonIgnore
    public boolean hasTitle() {
        return titleProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    @JsonIgnore
    public boolean hasDescription() {
        return descriptionProvided;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
        this.statusProvided = true;
    }

    @JsonIgnore
    public boolean hasStatus() {
        return statusProvided;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    @JsonIgnore
    public boolean hasOwnerId() {
        return ownerIdProvided;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
        this.membersProvided = true;
    }

    @JsonIgnore
    public boolean hasMembers() {
        return membersProvided;
    }
}
