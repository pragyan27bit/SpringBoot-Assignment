package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        return ProjectResponseDTO.from(findProjectOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.trim().isEmpty()) {
            throw new BadRequestException("Query parameter 'skill' must not be blank");
        }
        return projectRepository.findBySkillName(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        String title = dto.getProjectTitle().trim();
        Developer owner = findDeveloperOrThrow(dto.getOwnerId(), "Owner developer");

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperId(title, owner.getDeveloperId())) {
            throw new ConflictException(
                    "Project with title '" + title + "' already exists for owner id: " + owner.getDeveloperId());
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setDescription(dto.getDescription().trim());
        project.setOwner(owner);
        project.setGithubUrl(skillResolver.normalizeOptionalString(dto.getGithubUrl()));
        project.setTechStack(skillResolver.resolveSkills(dto.getTechStack()));
        replaceMembers(project, dto.getMembers());

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, ReplaceProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);
        String title = dto.getProjectTitle().trim();
        Developer owner = findDeveloperOrThrow(dto.getOwnerId(), "Owner developer");

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                title, owner.getDeveloperId(), id)) {
            throw new ConflictException(
                    "Project with title '" + title + "' already exists for owner id: " + owner.getDeveloperId());
        }

        existing.setProjectTitle(title);
        existing.setDescription(dto.getDescription().trim());
        existing.setOwner(owner);
        existing.setGithubUrl(skillResolver.normalizeOptionalString(dto.getGithubUrl()));
        existing.setTechStack(skillResolver.resolveSkills(dto.getTechStack()));
        replaceMembers(existing, dto.getMembers());

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);

        String targetTitle = existing.getProjectTitle();
        Developer targetOwner = existing.getOwner();
        boolean checkTitleOwnerConflict = false;

        if (dto.isFieldPresent("projectTitle")) {
            targetTitle = skillResolver.requireNonBlank(dto.getProjectTitle(), "projectTitle");
            checkTitleOwnerConflict = true;
        }
        if (dto.isFieldPresent("ownerId")) {
            if (dto.getOwnerId() == null) {
                throw new BadRequestException("Field 'ownerId' cannot be set to null");
            }
            targetOwner = findDeveloperOrThrow(dto.getOwnerId(), "Owner developer");
            checkTitleOwnerConflict = true;
        }
        if (checkTitleOwnerConflict && projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                targetTitle, targetOwner.getDeveloperId(), id)) {
            throw new ConflictException(
                    "Project with title '" + targetTitle + "' already exists for owner id: " + targetOwner.getDeveloperId());
        }

        existing.setProjectTitle(targetTitle);
        existing.setOwner(targetOwner);

        if (dto.isFieldPresent("description")) {
            existing.setDescription(skillResolver.requireNonBlank(dto.getDescription(), "description"));
        }
        if (dto.isFieldPresent("githubUrl")) {
            existing.setGithubUrl(skillResolver.normalizeOptionalString(dto.getGithubUrl()));
        }
        if (dto.isFieldPresent("techStack")) {
            existing.setTechStack(skillResolver.resolveSkills(dto.getTechStack()));
        }
        if (dto.isFieldPresent("members")) {
            replaceMembers(existing, dto.getMembers());
        }

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    }

    private Developer findDeveloperOrThrow(Long developerId, String label) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException(label + " not found with id: " + developerId));
    }

    private void replaceMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        if (project.getMembers() != null && !project.getMembers().isEmpty()) {
            project.getMembers().clear();
            if (project.getProjectId() != null) {
                // Flush orphan deletions before inserting new rows so unique (developer_id, project_id) is respected.
                projectRepository.flush();
            }
        }

        if (memberRequests == null || memberRequests.isEmpty()) {
            return;
        }

        Set<Long> seenDeveloperIds = new HashSet<>();
        List<ProjectMember> newMembers = new ArrayList<>();
        for (ProjectMemberRequestDTO req : memberRequests) {
            if (req == null || req.getDeveloperId() == null) {
                throw new BadRequestException("Each project member must specify a non-null developerId");
            }
            if (!seenDeveloperIds.add(req.getDeveloperId())) {
                throw new ConflictException("Duplicate member developerId in request: " + req.getDeveloperId());
            }
            Developer memberDev = findDeveloperOrThrow(req.getDeveloperId(), "Member developer");
            ProjectMemberRole role = req.getRole() != null ? req.getRole() : ProjectMemberRole.CONTRIBUTOR;
            newMembers.add(new ProjectMember(memberDev, project, role));
        }

        project.addMembers(newMembers);
    }
}
