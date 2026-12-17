package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DeveloperRepository provides all database operations for Developer entities.
 */
@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByEmail(String email);

    Optional<Developer> findByEmailIgnoreCase(String email);

    List<Developer> findByEmailContaining(String domainName);

    Optional<Developer> findByPhoneNumber(String phoneNumber);

    Optional<Developer> findByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndDeveloperIdNot(String email, Long developerId);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);

    boolean existsByGithubInURLIgnoreCase(String githubInURL);

    boolean existsByGithubInURLIgnoreCaseAndDeveloperIdNot(String githubInURL, Long developerId);

    boolean existsByLinkedInURLIgnoreCase(String linkedInURL);

    boolean existsByLinkedInURLIgnoreCaseAndDeveloperIdNot(String linkedInURL, Long developerId);

    /**
     * Custom JPQL query for skill-based search against the Developer -> Skill relationship.
     * Uses DISTINCT to avoid duplicate Developer rows when joining the skills collection.
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findDevelopersBySkill(@Param("skillName") String skillName);
}
