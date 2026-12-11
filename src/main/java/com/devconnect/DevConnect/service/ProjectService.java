package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequestDTO;

import java.util.List;

public interface ProjectService {

    List<ProjectResponseDTO> getAllProjects();

    ProjectResponseDTO getProjectById(Long id);

    List<ProjectResponseDTO> getProjectsBySkill(String skill);

    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);

    ProjectResponseDTO createProject(CreateProjectRequestDTO createProjectRequestDTO);

    ProjectResponseDTO replaceProject(Long id, ReplaceProjectRequestDTO replaceProjectRequestDTO);

    ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO patchProjectRequestDTO);
}
