package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DevConnectApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    @BeforeEach
    void cleanDatabase() {
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    @Test
    void developerCrudSearchAndConflictLifecycle() throws Exception {
        // 1. Create developer A
        String createA = """
                {
                  "name": "Alice Dev",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Backend Java engineer",
                  "githubUrl": "https://github.com/alicedev",
                  "linkedInUrl": "https://linkedin.com/in/alicedev",
                  "yearsOfExperience": 4.5,
                  "skills": ["Java", "Spring Boot", "java"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Dev"))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.5))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.activeProjectCount").value(0))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        Long aliceId = extractId(createResult.getResponse().getContentAsString());

        // 2. Duplicate email/phone conflict -> 409
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createA))
                .andExpect(status().isConflict());

        // 3. Create developer B
        String createB = """
                {
                  "name": "Bob Builder",
                  "email": "bob@devconnect.io",
                  "phoneNumber": "+919876543211",
                  "bio": "Frontend engineer",
                  "yearsOfExperience": 2.0,
                  "skills": ["React", "TypeScript"]
                }
                """;
        MvcResult createBResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createB))
                .andExpect(status().isCreated())
                .andReturn();
        Long bobId = extractId(createBResult.getResponse().getContentAsString());

        // 4. List all & get by ID
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Dev"));

        // 5. Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/{id}", 999999L))
                .andExpect(status().isNotFound());

        // 6. Skill search (matching case-insensitive & nonmatching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 7. Full update (PUT) replaces mutable fields and clears omitted optional fields
        String replaceA = """
                {
                  "name": "Alice Updated",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Staff Java engineer",
                  "yearsOfExperience": 6.0,
                  "skills": ["Java", "PostgreSQL"]
                }
                """;
        mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.bio").value("Staff Java engineer"))
                .andExpect(jsonPath("$.yearsOfExperience").value(6.0))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.linkedinUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // 8. PUT conflict with Bob's email -> 409
        String conflictPut = """
                {
                  "name": "Alice Conflict",
                  "email": "bob@devconnect.io",
                  "phoneNumber": "+919876543210",
                  "bio": "Conflict test",
                  "yearsOfExperience": 6.0
                }
                """;
        mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictPut))
                .andExpect(status().isConflict());

        // 9. PATCH keeps untouched fields unchanged and handles explicit null on optional fields
        String patchA = """
                {
                  "bio": "Principal engineer",
                  "githubUrl": "https://github.com/alice-principal"
                }
                """;
        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"))
                .andExpect(jsonPath("$.bio").value("Principal engineer"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/alice-principal"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // Explicit null clears optional githubUrl
        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUrl\": null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.bio").value("Principal engineer"));

        // Explicit null on required field -> 400
        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null}"))
                .andExpect(status().isBadRequest());

        // Conflict on PATCH -> 409
        mockMvc.perform(patch("/api/v1/developers/{id}", bobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"alice@devconnect.io\"}"))
                .andExpect(status().isConflict());

        // Search with optional name and count query parameters
        mockMvc.perform(get("/api/v1/developers/search")
                        .param("skill", "java")
                        .param("name", "alice")
                        .param("count", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        // Unknown IDs on PUT/PATCH -> 404
        mockMvc.perform(put("/api/v1/developers/{id}", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceA))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/developers/{id}", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\": \"Missing\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void projectCrudSkillSearchAndProjectsByDeveloperLifecycle() throws Exception {
        Long aliceId = createDeveloper("Alice", "alice@dc.io", "+919876543220", "Java dev", 5.0);
        Long bobId = createDeveloper("Bob", "bob@dc.io", "+919876543221", "React dev", 3.0);
        Long charlieId = createDeveloper("Charlie", "charlie@dc.io", "+919876543222", "QA dev", 1.5);

        // Developer with zero projects returns 200 with []
        mockMvc.perform(get("/api/v1/projects/developers/{id}", charlieId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 1. Create project owned by Alice with Bob as CONTRIBUTOR
        String createProject = """
                {
                  "projectTitle": "DevConnect Core",
                  "description": "Developer collaboration backend",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/devconnect/core",
                  "techStack": ["Java", "Spring Boot", "PostgreSQL"],
                  "members": [
                    { "developerId": %d, "role": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(aliceId, bobId);

        MvcResult projectRes = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProject))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Core"))
                .andExpect(jsonPath("$.owner.id").value(aliceId))
                .andExpect(jsonPath("$.owner.name").value("Alice"))
                .andExpect(jsonPath("$.owner.projectsOwned").doesNotExist())
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Java", "PostgreSQL", "Spring Boot")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(bobId))
                .andExpect(jsonPath("$.members[0].role").value("CONTRIBUTOR"))
                .andReturn();

        Long projectId = extractId(projectRes.getResponse().getContentAsString());

        // 2. Duplicate project title for same owner -> 409
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProject))
                .andExpect(status().isConflict());

        // 3. Unknown ownerId -> 404
        String missingOwnerProject = """
                {
                  "projectTitle": "Ghost Project",
                  "description": "Invalid owner",
                  "ownerId": 999999
                }
                """;
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingOwnerProject))
                .andExpect(status().isNotFound());

        // 4. Create second project owned by Bob where Alice is also listed as OWNER member (tests DISTINCT query)
        String createProject2 = """
                {
                  "projectTitle": "DevConnect UI",
                  "description": "Frontend portal",
                  "ownerId": %d,
                  "techStack": ["React", "TypeScript"],
                  "members": [
                    { "developerId": %d, "role": "MENTOR" },
                    { "developerId": %d, "role": "OWNER" }
                  ]
                }
                """.formatted(bobId, aliceId, bobId);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProject2))
                .andExpect(status().isCreated());

        // 5. Get all & get by ID & unknown ID
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Core"));

        mockMvc.perform(get("/api/v1/projects/{id}", 999999L))
                .andExpect(status().isNotFound());

        // 6. Skill search (matching & nonmatching)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Cobol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 7. Projects by developer ID (both owned and member, without duplicates)
        mockMvc.perform(get("/api/v1/projects/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", 999999L))
                .andExpect(status().isNotFound());

        // 8. Full update (PUT) including member replacement with same developerId
        String replaceProject = """
                {
                  "projectTitle": "DevConnect Core V2",
                  "description": "Updated architecture",
                  "ownerId": %d,
                  "techStack": ["Java", "Docker"],
                  "members": [
                    { "developerId": %d, "role": "ADMIN" }
                  ]
                }
                """.formatted(aliceId, bobId);

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceProject))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Core V2"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Docker", "Java")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"));

        // 9. Partial update (PATCH) leaves untouched fields unchanged
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": \"Patched description\", \"githubUrl\": \"https://github.com/dc/v2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Core V2"))
                .andExpect(jsonPath("$.description").value("Patched description"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/dc/v2"))
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Docker", "Java")));

        // Explicit null on optional githubUrl clears it; explicit null on projectTitle -> 400
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"githubUrl\": null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.githubUrl").value(nullValue()));

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectTitle\": null}"))
                .andExpect(status().isBadRequest());

        // Unknown IDs on PUT/PATCH -> 404
        mockMvc.perform(put("/api/v1/projects/{id}", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceProject))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/projects/{id}", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": \"Missing\"}"))
                .andExpect(status().isNotFound());

        // Developer activeProjectCount reflects owned projects
        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProjectCount").value(1));
    }

    private Long createDeveloper(String name, String email, String phone, String bio, double yoe) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "%s",
                  "yearsOfExperience": %.1f
                }
                """.formatted(name, email, phone, bio, yoe);
        MvcResult res = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(res.getResponse().getContentAsString());
    }

    private Long extractId(String json) {
        int idx = json.indexOf("\"id\":");
        if (idx < 0) {
            throw new IllegalStateException("Response JSON missing id: " + json);
        }
        int start = idx + 5;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }
}
