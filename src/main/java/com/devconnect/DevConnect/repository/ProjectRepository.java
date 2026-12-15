package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * ProjectRepository provides all database operations for Project entities.
 */
@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByStatus(ProjectStatus status);

    List<Project> findByOwnerDeveloperId(Long developerId);

    boolean existsByTitleIgnoreCaseAndOwnerDeveloperId(String title, Long ownerId);

    boolean existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(String title, Long ownerId, Long projectId);

    /**
     * Custom JPQL query for skill-based search across the Project entity relationships:
     * matches projects where either the owner or any enrolled ProjectMember developer
     * possesses the requested skill (case-insensitive).
     */
    @Query("""
            SELECT DISTINCT p FROM Project p
            LEFT JOIN p.owner o
            LEFT JOIN o.skills os
            LEFT JOIN p.members m
            LEFT JOIN m.developer md
            LEFT JOIN md.skills ms
            WHERE LOWER(os.name) = LOWER(:skillName)
               OR LOWER(ms.name) = LOWER(:skillName)
            """)
    List<Project> findProjectsBySkill(@Param("skillName") String skillName);

    /**
     * Custom JPQL query retrieving all projects associated with a developer either as
     * the project owner or as an enrolled project member. Uses DISTINCT to avoid duplicates.
     */
    @Query("""
            SELECT DISTINCT p FROM Project p
            LEFT JOIN p.members m
            WHERE p.owner.developerId = :developerId
               OR m.developer.developerId = :developerId
            """)
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);
}
