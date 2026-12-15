package com.devconnect.DevConnect.dto.developer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Request DTO for partial update of a Developer profile via PATCH /api/v1/developers/{id}.
 *
 * Tracks field presence via setter flags so omitted JSON fields remain unchanged,
 * while explicit null values follow documented rules:
 * - Nullable optional fields (city, gitHubUrl, linkedInUrl) are cleared (set to null).
 * - Non-nullable required fields (name, email, phoneNumber, bio, yearsOfExperience)
 *   and skillIds reject explicit null with 400 Bad Request (pass [] to clear skills).
 */
public class PatchDeveloperRequestDTO {

    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;
    @JsonIgnore
    private boolean nameProvided;

    @Email(message = "Email must be a valid email address")
    private String email;
    @JsonIgnore
    private boolean emailProvided;

    @Pattern(
            regexp = "^[+]?[0-9\\s()-]{7,20}$",
            message = "Phone number must be 7 to 20 characters and contain only digits, spaces, parentheses, hyphens, or an optional leading +"
    )
    private String phoneNumber;
    @JsonIgnore
    private boolean phoneNumberProvided;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;
    @JsonIgnore
    private boolean bioProvided;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;
    @JsonIgnore
    private boolean cityProvided;

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Double yearsOfExperience;
    @JsonIgnore
    private boolean yearsOfExperienceProvided;

    @Size(max = 255, message = "GitHub URL must not exceed 255 characters")
    @Pattern(
            regexp = "^$|^(https?://(www\\.)?github\\.com/)?[a-zA-Z0-9]([a-zA-Z0-9-]{0,37}[a-zA-Z0-9])?/?$",
            message = "GitHub handle/URL must be a valid GitHub username or https://github.com/<username> URL"
    )
    private String gitHubUrl;
    @JsonIgnore
    private boolean gitHubUrlProvided;

    @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
    private String linkedInUrl;
    @JsonIgnore
    private boolean linkedInUrlProvided;

    private List<Long> skillIds;
    @JsonIgnore
    private boolean skillIdsProvided;

    public PatchDeveloperRequestDTO() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    @JsonIgnore
    public boolean hasName() {
        return nameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    @JsonIgnore
    public boolean hasEmail() {
        return emailProvided;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        this.phoneNumberProvided = true;
    }

    @JsonIgnore
    public boolean hasPhoneNumber() {
        return phoneNumberProvided;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        this.bioProvided = true;
    }

    @JsonIgnore
    public boolean hasBio() {
        return bioProvided;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
        this.cityProvided = true;
    }

    @JsonIgnore
    public boolean hasCity() {
        return cityProvided;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        this.yearsOfExperienceProvided = true;
    }

    @JsonIgnore
    public boolean hasYearsOfExperience() {
        return yearsOfExperienceProvided;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
        this.gitHubUrlProvided = true;
    }

    @JsonIgnore
    public boolean hasGitHubUrl() {
        return gitHubUrlProvided;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        this.linkedInUrlProvided = true;
    }

    @JsonIgnore
    public boolean hasLinkedInUrl() {
        return linkedInUrlProvided;
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        this.skillIdsProvided = true;
    }

    @JsonIgnore
    public boolean hasSkillIds() {
        return skillIdsProvided;
    }
}
