package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Comment;
import com.example.taskmaster.entity.Task;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByTaskOrderByCreatedAtAsc(Task task);
}
