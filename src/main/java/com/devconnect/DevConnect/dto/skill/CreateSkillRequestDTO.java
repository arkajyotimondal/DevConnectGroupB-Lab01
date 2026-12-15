package com.devconnect.DevConnect.dto.skill;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a Skill record via POST /api/v1/skills.
 */
public class CreateSkillRequestDTO {

    @NotBlank(message = "Skill name is required and must not be blank")
    @Size(min = 1, max = 100, message = "Skill name must be between 1 and 100 characters")
    private String name;

    @NotBlank(message = "Skill category is required and must not be blank")
    @Size(min = 2, max = 100, message = "Skill category must be between 2 and 100 characters")
    private String category;

    public CreateSkillRequestDTO() {
    }

    public CreateSkillRequestDTO(String name, String category) {
        this.name = name;
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
