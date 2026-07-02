package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Attachment;
import com.example.taskmaster.entity.Comment;
import com.example.taskmaster.entity.Project;
import com.example.taskmaster.entity.ProjectMember;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.entity.UserRole;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class DomainRepositoryTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private AttachmentRepository attachmentRepository;

    @Test
    void persistsCoreDomainRelationships() {
        User owner = new User();
        owner.setName("Owner");
        owner.setEmail("owner@example.com");
        owner.setPasswordHash("hash");
        owner.setRole(UserRole.ADMIN);
        owner.setStatus("ACTIVE");
        owner = userRepository.save(owner);

        User assignee = new User();
        assignee.setName("Assignee");
        assignee.setEmail("assignee@example.com");
        assignee.setPasswordHash("hash");
        assignee.setRole(UserRole.USER);
        assignee.setStatus("ACTIVE");
        assignee = userRepository.save(assignee);

        Project project = new Project();
        project.setName("Project A");
        project.setDescription("Demo project");
        project.setOwner(owner);
        project = projectRepository.save(project);

        ProjectMember ownerMember = new ProjectMember();
        ownerMember.setProject(project);
        ownerMember.setUser(owner);
        ownerMember.setRoleInProject("OWNER");
        projectMemberRepository.save(ownerMember);

        ProjectMember assigneeMember = new ProjectMember();
        assigneeMember.setProject(project);
        assigneeMember.setUser(assignee);
        assigneeMember.setRoleInProject("MEMBER");
        projectMemberRepository.save(assigneeMember);

        Task task = new Task();
        task.setProject(project);
        task.setAssignee(assignee);
        task.setTitle("First task");
        task.setDescription("Task description");
        task.setStatus(TaskStatus.OPEN);
        task.setPriority(TaskPriority.HIGH);
        task.setDueDate(LocalDate.now().plusDays(7));
        task = taskRepository.save(task);

        Comment comment = new Comment();
        comment.setTask(task);
        comment.setAuthor(owner);
        comment.setContent("Looks good");
        comment = commentRepository.save(comment);

        Attachment attachment = new Attachment();
        attachment.setTask(task);
        attachment.setUploadedBy(owner);
        attachment.setFileName("spec.pdf");
        attachment.setStorageUrl("https://storage.example.com/spec.pdf");
        attachment.setFileSize(1024L);
        attachment.setContentType("application/pdf");
        attachment = attachmentRepository.save(attachment);

        assertThat(userRepository.findByEmail("owner@example.com")).isPresent();
        assertThat(projectRepository.findDistinctByMembers_User(owner)).hasSize(1);
        assertThat(projectMemberRepository.existsByProjectAndUser(project, assignee)).isTrue();
        assertThat(taskRepository.findByProjectAndAssignee(project, assignee)).hasSize(1);
        assertThat(commentRepository.findByTaskOrderByCreatedAtAsc(task)).containsExactly(comment);
        assertThat(attachmentRepository.findByTask(task)).containsExactly(attachment);
    }
}
