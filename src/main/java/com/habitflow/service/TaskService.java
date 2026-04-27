package com.habitflow.service;

import com.habitflow.entity.Task;
import com.habitflow.entity.User;
import com.habitflow.repository.TaskRepository;
import com.habitflow.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TaskService {
    @Autowired private TaskRepository taskRepository;
    @Autowired private UserRepository userRepository;

    public Task createTask(String email, Task task) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        task.setUser(user);
        return taskRepository.save(task);
    }

    public List<Task> getTasks(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return taskRepository.findByUserId(user.getId());
    }

    public Task updateTask(String email, Long id, Task update) {
        Task task = taskRepository.findById(id).orElseThrow();
        validateOwnership(email, task.getUser());
        task.setTitle(update.getTitle());
        task.setCompleted(update.isCompleted());
        return taskRepository.save(task);
    }

    public void deleteTask(String email, Long id) {
        Task task = taskRepository.findById(id).orElseThrow();
        validateOwnership(email, task.getUser());
        taskRepository.deleteById(id);
    }

    private void validateOwnership(String email, User user) {
        if (user == null || !user.getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this task");
        }
    }
}
