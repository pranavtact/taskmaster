package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Attachment;
import com.example.taskmaster.entity.Task;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    List<Attachment> findByTask(Task task);

    List<Attachment> findByTaskOrderByCreatedAtAsc(Task task);
}
