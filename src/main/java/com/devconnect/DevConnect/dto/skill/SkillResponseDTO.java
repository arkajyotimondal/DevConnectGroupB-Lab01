package com.devconnect.DevConnect.dto.skill;

import com.devconnect.DevConnect.model.Skill;

/**
 * Response DTO representing a Skill record.
 */
public class SkillResponseDTO {

    private Long id;
    private String name;
    private String category;

    public SkillResponseDTO() {
    }

    public static SkillResponseDTO from(Skill skill) {
        SkillResponseDTO dto = new SkillResponseDTO();
        dto.id = skill.getSkillId();
        dto.name = skill.getName();
        dto.category = skill.getCategory();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }
}
