package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        if (skill == null || skill.trim().isEmpty()) {
            throw new BadRequestException("Query parameter 'skill' must not be blank");
        }
        String trimmedSkill = skill.trim();
        List<Developer> matches = (name != null && !name.trim().isEmpty())
                ? developerRepository.getDeveloperBySkillAndName(trimmedSkill, name.trim())
                : developerRepository.getDeveloperBySkill(trimmedSkill);

        return matches.stream()
                .limit(count > 0 ? count : Long.MAX_VALUE)
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        String email = dto.getEmail().trim();
        String phone = dto.getPhoneNumber().trim();

        if (developerRepository.existsByEmailOrPhoneNumber(email, phone)) {
            throw new ConflictException("A developer with the given email or phone number already exists");
        }

        Developer developer = new Developer();
        applyMutableFields(
                developer,
                dto.getName().trim(),
                email,
                phone,
                dto.getBio().trim(),
                dto.getGithubUrl(),
                dto.getLinkedInUrl(),
                dto.getYearsOfExperience(),
                dto.getSkills()
        );

        Developer saved = developerRepository.save(developer);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, ReplaceDeveloperRequestDTO dto) {
        Developer existing = findDeveloperOrThrow(developerId);
        String email = dto.getEmail().trim();
        String phone = dto.getPhoneNumber().trim();

        validateUniqueContactForUpdate(developerId, email, phone);

        applyMutableFields(
                existing,
                dto.getName().trim(),
                email,
                phone,
                dto.getBio().trim(),
                dto.getGithubUrl(),
                dto.getLinkedInUrl(),
                dto.getYearsOfExperience(),
                dto.getSkills()
        );

        Developer saved = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer existing = findDeveloperOrThrow(developerId);

        if (dto.isFieldPresent("name")) {
            existing.setName(skillResolver.requireNonBlank(dto.getName(), "name"));
        }
        if (dto.isFieldPresent("email")) {
            String newEmail = skillResolver.requireNonBlank(dto.getEmail(), "email");
            if (developerRepository.existsByEmailAndDeveloperIdNot(newEmail, developerId)) {
                throw new ConflictException("A developer with email '" + newEmail + "' already exists");
            }
            existing.setEmail(newEmail);
        }
        if (dto.isFieldPresent("phoneNumber")) {
            String newPhone = skillResolver.requireNonBlank(dto.getPhoneNumber(), "phoneNumber");
            if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(newPhone, developerId)) {
                throw new ConflictException("A developer with phone number '" + newPhone + "' already exists");
            }
            existing.setPhoneNumber(newPhone);
        }
        if (dto.isFieldPresent("bio")) {
            existing.setBio(skillResolver.requireNonBlank(dto.getBio(), "bio"));
        }
        if (dto.isFieldPresent("yearsOfExperience")) {
            if (dto.getYearsOfExperience() == null) {
                throw new BadRequestException("Field 'yearsOfExperience' cannot be set to null");
            }
            existing.setYearsOfExperience(dto.getYearsOfExperience());
        }
        if (dto.isFieldPresent("githubUrl")) {
            existing.setGitHubURL(skillResolver.normalizeOptionalString(dto.getGithubUrl()));
        }
        if (dto.isFieldPresent("linkedInUrl")) {
            existing.setLinkedInURL(skillResolver.normalizeOptionalString(dto.getLinkedInUrl()));
        }
        if (dto.isFieldPresent("skills")) {
            existing.setSkills(skillResolver.resolveSkills(dto.getSkills()));
        }

        Developer saved = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private void validateUniqueContactForUpdate(Long developerId, String email, String phone) {
        if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new ConflictException("A developer with email '" + email + "' already exists");
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
            throw new ConflictException("A developer with phone number '" + phone + "' already exists");
        }
    }

    private void applyMutableFields(
            Developer developer,
            String name,
            String email,
            String phone,
            String bio,
            String githubUrl,
            String linkedInUrl,
            Double yearsOfExperience,
            List<String> skills
    ) {
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(bio);
        developer.setGitHubURL(skillResolver.normalizeOptionalString(githubUrl));
        developer.setLinkedInURL(skillResolver.normalizeOptionalString(linkedInUrl));
        developer.setYearsOfExperience(yearsOfExperience);
        developer.setSkills(skillResolver.resolveSkills(skills));
    }
}
