package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.CreateSkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;

import java.util.List;

public interface SkillService {

    List<SkillResponseDTO> getAllSkills();

    SkillResponseDTO getSkillById(Long skillId);

    SkillResponseDTO createSkill(CreateSkillRequestDTO requestDTO);
}
