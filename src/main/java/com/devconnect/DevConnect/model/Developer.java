package com.devconnect.DevConnect.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "developers")
//@IdClass(DeveloperPrimaryKey.class)
public class Developer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "developer_id",
            insertable = false)
    private Long developerId;

//    @EmbeddedId
//    private DeveloperPrimaryKey developerPrimaryKey;

    @Column(name = "developer_name",
            nullable = false)
    private String name;

    @Column(name = "developer_email",
            nullable = false,
            unique = true)
    private String email;

    @Column(name = "developer_phone_number",
            nullable = false,
            unique = true)
    private String phoneNumber;

    @Column(name = "bio",
            nullable = false)
    private String bio;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "developer_skills",
            joinColumns = @JoinColumn(name = "developer_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private List<Skill> skills;

    @Column(name = "linkedin_url")
    private String linkedInURL;

    @Column(name = "github_url")
    private String gitHubURL;

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "update_at",
            nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "developer", fetch =  FetchType.LAZY)
    @JsonIgnore
    private List<ProjectMember> projectsEnrolled;

    @OneToMany(mappedBy = "owner", fetch =  FetchType.LAZY)
    @JsonIgnore
    private List<Project> projectsOwned;

    @Column(name = "years_of_experience")
    private Double yearsOfExperience;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }



    public Developer() {} // No arg constructor --> Required by Spring JPA

    public Developer(String name, String email, String phoneNumber) {
        this.name = name;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.skills = new ArrayList<>();
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
    public String getBio() {
        return bio;
    }
    public void setBio(String bio) {
        this.bio = bio;
    }
    public List<Skill> getSkills() {
        return skills;
    }

    public void setSkills(List<Skill> skills) {
        this.skills = skills == null ? new ArrayList<>() : new ArrayList<>(skills);
    }

    public void addSkills(List<Skill> skills) {
        if (skills == null) {
            return;
        }
        if(this.skills == null) {
            this.skills = new ArrayList<>();
        }

        this.skills.addAll(skills);
    }

    public void addSkill(Skill skill) {
        if(this.skills == null) {
            this.skills = new ArrayList<>();
        }
        this.skills.add(skill);
    }


    public String getLinkedInURL() {
        return linkedInURL;
    }

    public void setLinkedInURL(String linkedInURL) {
        this.linkedInURL = linkedInURL;
    }

    public String getGitHubURL() {
        return gitHubURL;
    }

    public void setGitHubURL(String gitHubURL) {
        this.gitHubURL = gitHubURL;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ProjectMember> getProjectsEnrolled() {
        return projectsEnrolled;
    }

    public void setProjectsEnrolled(List<ProjectMember> projectsEnrolled) {
        this.projectsEnrolled = projectsEnrolled;
    }

    public List<Project> getProjectsOwned() {
        return projectsOwned;
    }

    public void setProjectsOwned(List<Project> projectsOwned) {
        this.projectsOwned = projectsOwned;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public int getActiveProjectCount() {
        return projectsOwned == null ? 0 : projectsOwned.size();
    }
}
