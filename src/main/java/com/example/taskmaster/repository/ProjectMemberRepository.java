package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Project;
import com.example.taskmaster.entity.ProjectMember;
import com.example.taskmaster.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    Optional<ProjectMember> findByProjectAndUser(Project project, User user);

    List<ProjectMember> findByProject(Project project);

    boolean existsByProjectAndUser(Project project, User user);
}
