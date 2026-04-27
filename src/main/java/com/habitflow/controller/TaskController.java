package com.habitflow.controller;

import com.habitflow.entity.Task;
import com.habitflow.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<Task> create(Principal principal, @RequestBody Task task) {
        return ResponseEntity.ok(taskService.createTask(principal.getName(), task));
    }

    @GetMapping
    public ResponseEntity<List<Task>> list(Principal principal) {
        return ResponseEntity.ok(taskService.getTasks(principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Task> update(Principal principal, @PathVariable Long id, @RequestBody Task task) {
        return ResponseEntity.ok(taskService.updateTask(principal.getName(), id, task));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(Principal principal, @PathVariable Long id) {
        taskService.deleteTask(principal.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
