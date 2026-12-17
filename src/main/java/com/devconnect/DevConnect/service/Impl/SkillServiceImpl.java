package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.skill.CreateSkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillResponseDTO> getAllSkills() {
        return skillRepository.findAllByOrderByNameAsc()
                .stream()
                .map(SkillResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public SkillResponseDTO getSkillById(Long skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", "skillId", skillId));
        return SkillResponseDTO.from(skill);
    }

    @Override
    @Transactional
    public SkillResponseDTO createSkill(CreateSkillRequestDTO requestDTO) {
        String name = requestDTO.getName().trim();
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Skill", "name", name);
        }

        Skill skill = new Skill(name, requestDTO.getCategory().trim());
        Skill saved = skillRepository.save(skill);
        return SkillResponseDTO.from(saved);
    }
}
