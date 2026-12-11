package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Partial-update request DTO for PATCH /api/v1/projects/{id}.
 * Tracks which JSON fields were explicitly supplied so omitted fields remain unchanged.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Project title must be between 2 and 150 characters")
    private String projectTitle;

    @Size(max = 3000, message = "Description must not exceed 3000 characters")
    private String description;

    private Long ownerId;

    @URL(message = "Please enter a valid GitHub URL")
    private String githubUrl;

    private List<String> techStack;

    @Valid
    private List<ProjectMemberRequestDTO> members;

    @JsonIgnore
    private final Set<String> presentFields = new HashSet<>();

    public PatchProjectRequestDTO() {}

    public boolean isFieldPresent(String fieldName) {
        return presentFields.contains(fieldName);
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.presentFields.add("projectTitle");
        this.projectTitle = projectTitle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.presentFields.add("description");
        this.description = description;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.presentFields.add("ownerId");
        this.ownerId = ownerId;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.presentFields.add("githubUrl");
        this.githubUrl = githubUrl;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.presentFields.add("techStack");
        this.techStack = techStack;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.presentFields.add("members");
        this.members = members;
    }
}
