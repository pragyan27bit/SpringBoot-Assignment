package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;

import java.time.LocalDateTime;

/**
 * Bounded summary DTO representing a ProjectMember in ProjectResponseDTO.
 */
public class ProjectMemberSummaryDTO {

    private Long developerId;
    private String developerName;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;

    public ProjectMemberSummaryDTO() {}

    public static ProjectMemberSummaryDTO from(ProjectMember member) {
        ProjectMemberSummaryDTO dto = new ProjectMemberSummaryDTO();
        if (member.getDeveloper() != null) {
            dto.developerId = member.getDeveloper().getDeveloperId();
            dto.developerName = member.getDeveloper().getName();
        }
        dto.role = member.getRole();
        dto.joinedAt = member.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public void setDeveloperName(String developerName) {
        this.developerName = developerName;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
