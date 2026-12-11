package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared helper for resolving Skill entities by name and validating/normalizing text inputs.
 */
@Component
public class SkillResolver {

    private static final String DEFAULT_CATEGORY = "General";

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * Resolves a list of skill names into persisted Skill entities, creating any missing skills.
     * Deduplicates names case-insensitively while preserving order.
     */
    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String rawName : skillNames) {
            if (rawName == null) {
                continue;
            }
            String trimmed = rawName.trim();
            if (!trimmed.isEmpty()) {
                uniqueNames.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }

        List<Skill> resolved = new ArrayList<>();
        for (String skillName : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(skillName)
                    .orElseGet(() -> skillRepository.save(new Skill(skillName, DEFAULT_CATEGORY)));
            resolved.add(skill);
        }
        return resolved;
    }

    /**
     * Normalizes optional string fields (such as URLs) so blank strings become null.
     */
    public String normalizeOptionalString(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * Ensures a required string field provided in a PATCH request is neither null nor blank.
     */
    public String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new BadRequestException("Field '" + fieldName + "' cannot be null or blank");
        }
        return value.trim();
    }
}
