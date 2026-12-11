package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Developer;

/**
 * Bounded summary DTO representing a Developer inside Project responses
 * without exposing nested entity graphs or sensitive fields.
 */
public class DeveloperSummaryDTO {

    private Long id;
    private String name;
    private String email;

    public DeveloperSummaryDTO() {}

    public DeveloperSummaryDTO(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public static DeveloperSummaryDTO from(Developer developer) {
        if (developer == null) {
            return null;
        }
        return new DeveloperSummaryDTO(
                developer.getDeveloperId(),
                developer.getName(),
                developer.getEmail()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
}
