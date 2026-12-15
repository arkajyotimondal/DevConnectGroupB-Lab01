package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.ProjectMember;

import java.time.LocalDateTime;

/**
 * Bounded summary DTO representing a ProjectMember inside Project responses.
 */
public class ProjectMemberResponseDTO {

    private Long developerId;
    private String developerName;
    private String developerEmail;
    private MemberRole memberRole;
    private LocalDateTime joinedAt;

    public ProjectMemberResponseDTO() {
    }

    public static ProjectMemberResponseDTO from(ProjectMember member) {
        ProjectMemberResponseDTO dto = new ProjectMemberResponseDTO();
        if (member.getDeveloper() != null) {
            dto.developerId = member.getDeveloper().getDeveloperId();
            dto.developerName = member.getDeveloper().getName();
            dto.developerEmail = member.getDeveloper().getEmail();
        }
        dto.memberRole = member.getMemberRole();
        dto.joinedAt = member.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public String getDeveloperEmail() {
        return developerEmail;
    }

    public MemberRole getMemberRole() {
        return memberRole;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
