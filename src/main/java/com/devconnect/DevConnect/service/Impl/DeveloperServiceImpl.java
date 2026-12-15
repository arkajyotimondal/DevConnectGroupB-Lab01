package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'skill' must not be blank");
        }
        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        String email = requestDTO.getEmail().trim();
        String phoneNumber = requestDTO.getPhoneNumber().trim();
        String gitHubUrl = normalizeOptionalString(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeOptionalString(requestDTO.getLinkedInUrl());

        validateUniqueConstraints(email, phoneNumber, gitHubUrl, linkedInUrl, null);

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName().trim());
        newDeveloper.setEmail(email);
        newDeveloper.setPhoneNumber(phoneNumber);
        newDeveloper.setBio(requestDTO.getBio().trim());
        newDeveloper.setCity(normalizeOptionalString(requestDTO.getCity()));
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(gitHubUrl);
        newDeveloper.setLinkedInURL(linkedInUrl);
        newDeveloper.setSkills(resolveSkills(requestDTO.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        String email = requestDTO.getEmail().trim();
        String phoneNumber = requestDTO.getPhoneNumber().trim();
        String gitHubUrl = normalizeOptionalString(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeOptionalString(requestDTO.getLinkedInUrl());

        validateUniqueConstraints(email, phoneNumber, gitHubUrl, linkedInUrl, developerId);

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(email);
        existing.setPhoneNumber(phoneNumber);
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(normalizeOptionalString(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(gitHubUrl);
        existing.setLinkedInURL(linkedInUrl);
        existing.setSkills(resolveSkills(requestDTO.getSkillIds()));

        Developer savedDeveloper = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        String nextName = existing.getName();
        if (requestDTO.hasName()) {
            nextName = requireNonBlank(requestDTO.getName(), "name");
        }

        String nextEmail = existing.getEmail();
        if (requestDTO.hasEmail()) {
            nextEmail = requireNonBlank(requestDTO.getEmail(), "email");
        }

        String nextPhone = existing.getPhoneNumber();
        if (requestDTO.hasPhoneNumber()) {
            nextPhone = requireNonBlank(requestDTO.getPhoneNumber(), "phoneNumber");
        }

        String nextBio = existing.getBio();
        if (requestDTO.hasBio()) {
            nextBio = requireNonBlank(requestDTO.getBio(), "bio");
        }

        Double nextYears = existing.getYearsOfExperience();
        if (requestDTO.hasYearsOfExperience()) {
            if (requestDTO.getYearsOfExperience() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'yearsOfExperience' cannot be null");
            }
            nextYears = requestDTO.getYearsOfExperience();
        }

        String nextCity = existing.getCity();
        if (requestDTO.hasCity()) {
            nextCity = normalizeOptionalString(requestDTO.getCity());
        }

        String nextGitHubUrl = existing.getGithubInURL();
        if (requestDTO.hasGitHubUrl()) {
            nextGitHubUrl = normalizeOptionalString(requestDTO.getGitHubUrl());
        }

        String nextLinkedInUrl = existing.getLinkedInURL();
        if (requestDTO.hasLinkedInUrl()) {
            nextLinkedInUrl = normalizeOptionalString(requestDTO.getLinkedInUrl());
        }

        List<Skill> nextSkills = null;
        boolean updateSkills = requestDTO.hasSkillIds();
        if (updateSkills) {
            if (requestDTO.getSkillIds() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Field 'skillIds' cannot be null; pass an empty array [] to clear skills"
                );
            }
            nextSkills = resolveSkills(requestDTO.getSkillIds());
        }

        validateUniqueConstraints(nextEmail, nextPhone, nextGitHubUrl, nextLinkedInUrl, developerId);

        existing.setName(nextName);
        existing.setEmail(nextEmail);
        existing.setPhoneNumber(nextPhone);
        existing.setBio(nextBio);
        existing.setYearsOfExperience(nextYears);
        existing.setCity(nextCity);
        existing.setGithubInURL(nextGitHubUrl);
        existing.setLinkedInURL(nextLinkedInUrl);
        if (updateSkills) {
            existing.setSkills(nextSkills);
        }

        Developer savedDeveloper = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Developer not found with id: " + developerId
                ));
    }

    private void validateUniqueConstraints(
            String email,
            String phoneNumber,
            String gitHubUrl,
            String linkedInUrl,
            Long excludedDeveloperId) {

        boolean emailConflict = excludedDeveloperId == null
                ? developerRepository.existsByEmailIgnoreCase(email)
                : developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, excludedDeveloperId);
        if (emailConflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A developer with email '" + email + "' already exists"
            );
        }

        boolean phoneConflict = excludedDeveloperId == null
                ? developerRepository.existsByPhoneNumber(phoneNumber)
                : developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, excludedDeveloperId);
        if (phoneConflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A developer with phone number '" + phoneNumber + "' already exists"
            );
        }

        if (gitHubUrl != null) {
            boolean githubConflict = excludedDeveloperId == null
                    ? developerRepository.existsByGithubInURLIgnoreCase(gitHubUrl)
                    : developerRepository.existsByGithubInURLIgnoreCaseAndDeveloperIdNot(gitHubUrl, excludedDeveloperId);
            if (githubConflict) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A developer with GitHub URL '" + gitHubUrl + "' already exists"
                );
            }
        }

        if (linkedInUrl != null) {
            boolean linkedInConflict = excludedDeveloperId == null
                    ? developerRepository.existsByLinkedInURLIgnoreCase(linkedInUrl)
                    : developerRepository.existsByLinkedInURLIgnoreCaseAndDeveloperIdNot(linkedInUrl, excludedDeveloperId);
            if (linkedInConflict) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A developer with LinkedIn URL '" + linkedInUrl + "' already exists"
                );
            }
        }
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long skillId : skillIds) {
            if (skillId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skillIds must not contain null entries");
            }
            uniqueIds.add(skillId);
        }

        Map<Long, Skill> skillMap = skillRepository.findAllById(uniqueIds)
                .stream()
                .collect(Collectors.toMap(Skill::getSkillId, Function.identity()));

        List<Long> missingIds = uniqueIds.stream()
                .filter(id -> !skillMap.containsKey(id))
                .collect(Collectors.toList());
        if (!missingIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Skill(s) not found for id(s): " + missingIds
            );
        }

        List<Skill> resolved = new ArrayList<>(uniqueIds.size());
        for (Long id : uniqueIds) {
            resolved.add(skillMap.get(id));
        }
        return resolved;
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

    private String normalizeOptionalString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
