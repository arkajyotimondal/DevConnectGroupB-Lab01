package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DevConnectApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SkillRepository skillRepository;

    @Test
    void developerCrudSearchPutPatchAndConflictsWorkEndToEnd() throws Exception {
        Skill javaSkill = skillRepository.findByNameIgnoreCase("Java").orElseThrow();
        Skill springSkill = skillRepository.findByNameIgnoreCase("Spring Boot").orElseThrow();
        Skill reactSkill = skillRepository.findByNameIgnoreCase("React").orElseThrow();

        String createPayload = """
                {
                  "name": "Alice Tester",
                  "email": "alice.test@devconnect.io",
                  "phoneNumber": "+91 9876543210",
                  "bio": "Backend engineer specializing in Java",
                  "city": "Bengaluru",
                  "yearsOfExperience": 4.5,
                  "gitHubUrl": "https://github.com/alicetester",
                  "linkedInUrl": "https://linkedin.com/in/alicetester",
                  "skillIds": [%d, %d]
                }
                """.formatted(javaSkill.getSkillId(), springSkill.getSkillId());

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("Alice Tester")))
                .andExpect(jsonPath("$.city", is("Bengaluru")))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andReturn();

        JsonNode createdDev = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long devId = createdDev.get("id").asLong();

        // Duplicate email -> 409 Conflict with ErrorResponseDTO
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Alice",
                                  "email": "ALICE.TEST@devconnect.io",
                                  "phoneNumber": "+91 9999999999",
                                  "bio": "Duplicate email check",
                                  "yearsOfExperience": 2.0
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.error", is("Conflict")))
                .andExpect(jsonPath("$.path", is("/api/v1/developers")));

        // Bean Validation error -> 400 Bad Request with field errors map
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "phoneNumber": "",
                                  "bio": "",
                                  "yearsOfExperience": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message", is("Validation failed for one or more fields")))
                .andExpect(jsonPath("$.path", is("/api/v1/developers")))
                .andExpect(jsonPath("$.timestamp", notNullValue()))
                .andExpect(jsonPath("$.errors.email", notNullValue()))
                .andExpect(jsonPath("$.errors.name", notNullValue()));

        // Retrieve by ID -> 200 OK
        mockMvc.perform(get("/api/v1/developers/{id}", devId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) devId)))
                .andExpect(jsonPath("$.email", is("alice.test@devconnect.io")));

        // Unknown ID -> 404 Not Found with ErrorResponseDTO
        mockMvc.perform(get("/api/v1/developers/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.path", is("/api/v1/developers/999999")));

        // List all -> 200 OK
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("alice.test@devconnect.io")));

        // Skill search (case-insensitive) -> matching 200 OK, non-matching 204 No Content
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) devId)));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "NonExistentSkillXYZ"))
                .andExpect(status().isNoContent());

        // PATCH: omitted fields stay unchanged; explicit null clears nullable city
        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "Updated backend bio",
                                  "city": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Tester")))
                .andExpect(jsonPath("$.email", is("alice.test@devconnect.io")))
                .andExpect(jsonPath("$.bio", is("Updated backend bio")))
                .andExpect(jsonPath("$.city", nullValue()))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")));

        // PATCH: explicit null on non-nullable required field -> 400 Bad Request
        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        // PUT: full replacement updates all mutable fields and replaces skills
        mockMvc.perform(put("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Replaced",
                                  "email": "alice.replaced@devconnect.io",
                                  "phoneNumber": "+91 9876543211",
                                  "bio": "Fullstack engineer",
                                  "yearsOfExperience": 5.0,
                                  "skillIds": [%d]
                                }
                                """.formatted(reactSkill.getSkillId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Alice Replaced")))
                .andExpect(jsonPath("$.email", is("alice.replaced@devconnect.io")))
                .andExpect(jsonPath("$.githubUrl", nullValue()))
                .andExpect(jsonPath("$.linkedinUrl", nullValue()))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("React")));
    }

    @Test
    void projectCrudSkillSearchByDeveloperPutPatchAndConflictsWorkEndToEnd() throws Exception {
        Skill javaSkill = skillRepository.findByNameIgnoreCase("Java").orElseThrow();
        Skill dockerSkill = skillRepository.findByNameIgnoreCase("Docker").orElseThrow();

        long ownerId = createDeveloper(
                "Owner Dev", "owner.test@devconnect.io", "+91 9111111111", javaSkill.getSkillId());
        long memberId = createDeveloper(
                "Member Dev", "member.test@devconnect.io", "+91 9222222222", javaSkill.getSkillId());
        long extraDevId = createDeveloper(
                "Extra Dev", "extra.test@devconnect.io", "+91 9333333333", dockerSkill.getSkillId());

        // Create Project where both owner and member have "Java" (also tests owner in members for distinctness)
        String createProjectPayload = """
                {
                  "title": "DevConnect Platform",
                  "description": "Developer collaboration backend",
                  "status": "OPEN",
                  "ownerId": %d,
                  "members": [
                    { "developerId": %d, "memberRole": "OWNER" },
                    { "developerId": %d, "memberRole": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(ownerId, ownerId, memberId);

        MvcResult projectResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title", is("DevConnect Platform")))
                .andExpect(jsonPath("$.owner.id", is((int) ownerId)))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andReturn();

        long projectId = objectMapper.readTree(projectResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Duplicate project title for same owner -> 409 Conflict
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isConflict());

        // Duplicate member developerId in members payload -> 409 Conflict
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Another Project",
                                  "description": "Testing duplicate member check",
                                  "ownerId": %d,
                                  "members": [
                                    { "developerId": %d, "memberRole": "CONTRIBUTOR" },
                                    { "developerId": %d, "memberRole": "ADMIN" }
                                  ]
                                }
                                """.formatted(ownerId, memberId, memberId)))
                .andExpect(status().isConflict());

        // Unknown owner -> 404 Not Found
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Ghost Project",
                                  "description": "Missing owner",
                                  "ownerId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Get by ID -> 200 OK; Unknown ID -> 404 Not Found
        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) projectId)))
                .andExpect(jsonPath("$.owner.name", is("Owner Dev")));

        mockMvc.perform(get("/api/v1/projects/{id}", 999999L))
                .andExpect(status().isNotFound());

        // Skill-based search: no duplicate rows even though both owner and member have "Java"
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + projectId + ")]", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "UnknownSkillXYZ"))
                .andExpect(status().isNoContent());

        // Projects by developer ID (both /projects/developer/{id} and /developers/{id}/projects)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) projectId)));

        mockMvc.perform(get("/api/v1/developers/{id}/projects", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) projectId)));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", 999999L))
                .andExpect(status().isNotFound());

        // PATCH project: update only status; title, description, owner, members stay unchanged
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("IN_PROGRESS")))
                .andExpect(jsonPath("$.title", is("DevConnect Platform")))
                .andExpect(jsonPath("$.members", hasSize(2)));

        // PATCH explicit null on non-nullable status -> 400 Bad Request
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        // PUT project: replace title, description, status, members (swap in extraDevId with Docker skill)
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect V2",
                                  "description": "Updated architecture",
                                  "status": "COMPLETED",
                                  "ownerId": %d,
                                  "members": [
                                    { "developerId": %d, "memberRole": "MENTOR" }
                                  ]
                                }
                                """.formatted(ownerId, extraDevId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("DevConnect V2")))
                .andExpect(jsonPath("$.status", is("COMPLETED")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId", is((int) extraDevId)))
                .andExpect(jsonPath("$.members[0].memberRole", is("MENTOR")));

        // Now Docker skill search finds project via its new member
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "docker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + projectId + ")]", hasSize(1)));
    }

    @Test
    void skillEndpointsAndUpdateConflictAndClearCasesWork() throws Exception {
        // List seeded skills
        mockMvc.perform(get("/api/v1/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Java")));

        // Create new skill -> 201 Created, duplicate -> 409 Conflict
        MvcResult skillResult = mockMvc.perform(post("/api/v1/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "GraphQL",
                                  "category": "API"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("GraphQL")))
                .andReturn();

        long graphQlId = objectMapper.readTree(skillResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/v1/skills/{id}", graphQlId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category", is("API")));

        mockMvc.perform(post("/api/v1/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "graphql",
                                  "category": "API"
                                }
                                """))
                .andExpect(status().isConflict());

        long dev1 = createDeveloper("Dev One", "one@devconnect.io", "+91 9000000001", graphQlId);
        long dev2 = createDeveloper("Dev Two", "two@devconnect.io", "+91 9000000002", graphQlId);

        // PATCH dev2 with dev1's email -> 409 Conflict
        mockMvc.perform(patch("/api/v1/developers/{id}", dev2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "one@devconnect.io"
                                }
                                """))
                .andExpect(status().isConflict());

        // PATCH dev1 with [] clears skills; explicit null on skillIds -> 400
        mockMvc.perform(patch("/api/v1/developers/{id}", dev1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "skillIds": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/developers/{id}", dev1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "skillIds": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills", hasSize(0)));
    }

    private long createDeveloper(String name, String email, String phone, Long skillId) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Test developer profile",
                  "yearsOfExperience": 3.0,
                  "skillIds": [%d]
                }
                """.formatted(name, email, phone, skillId);

        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
