package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Project;
import com.example.taskmaster.entity.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByOwner(User owner);

    List<Project> findDistinctByMembers_User(User user);
}
