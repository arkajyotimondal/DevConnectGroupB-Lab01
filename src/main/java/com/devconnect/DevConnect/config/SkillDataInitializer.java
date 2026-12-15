package com.devconnect.DevConnect.config;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds starter Skill catalog records idempotently so fresh databases have skills
 * ready for Developer creation and skill-based search queries.
 */
@Component
public class SkillDataInitializer implements CommandLineRunner {

    private final SkillRepository skillRepository;

    public SkillDataInitializer(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public void run(String... args) {
        List<Skill> defaultSkills = List.of(
                new Skill("Java", "Backend"),
                new Skill("Spring Boot", "Backend"),
                new Skill("PostgreSQL", "Database"),
                new Skill("Python", "Backend"),
                new Skill("JavaScript", "Frontend"),
                new Skill("TypeScript", "Frontend"),
                new Skill("React", "Frontend"),
                new Skill("Docker", "DevOps"),
                new Skill("Kubernetes", "DevOps"),
                new Skill("SQL", "Database")
        );

        for (Skill skill : defaultSkills) {
            if (!skillRepository.existsByNameIgnoreCase(skill.getName())) {
                skillRepository.save(skill);
            }
        }
    }
}
