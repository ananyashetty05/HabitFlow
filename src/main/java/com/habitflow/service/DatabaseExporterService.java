package com.habitflow.service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.habitflow.entity.AIInteraction;
import com.habitflow.entity.Habit;
import com.habitflow.entity.HabitLog;
import com.habitflow.entity.Note;
import com.habitflow.entity.Task;
import com.habitflow.entity.User;
import com.habitflow.repository.AIInteractionRepository;
import com.habitflow.repository.HabitLogRepository;
import com.habitflow.repository.HabitRepository;
import com.habitflow.repository.NoteRepository;
import com.habitflow.repository.TaskRepository;
import com.habitflow.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseExporterService {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter SQL_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserRepository userRepository;
    private final HabitRepository habitRepository;
    private final HabitLogRepository habitLogRepository;
    private final TaskRepository taskRepository;
    private final NoteRepository noteRepository;
    private final AIInteractionRepository aiInteractionRepository;

    @EventListener(ContextClosedEvent.class)
    @Transactional(readOnly = true)
    public void exportDataOnShutdown() {
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        Path exportDir = Paths.get("data", "exports");
        Path textExportFile = exportDir.resolve("habitflow_backup_" + timestamp + ".txt");
        Path sqlExportFile = exportDir.resolve("habitflow_backup_" + timestamp + ".sql");

        try {
            Files.createDirectories(exportDir);
            try (BufferedWriter writer = Files.newBufferedWriter(textExportFile, StandardCharsets.UTF_8)) {
                writer.write("=== HabitFlow Database Export ===");
                writer.newLine();
                writer.write("Timestamp: " + timestamp);
                writer.newLine();
                writer.newLine();

                writeUsers(writer, userRepository.findAll());
                writeHabits(writer, habitRepository.findAll());
                writeHabitLogs(writer, habitLogRepository.findAll());
                writeTasks(writer, taskRepository.findAll());
                writeNotes(writer, noteRepository.findAll());
                writeAiInteractions(writer, aiInteractionRepository.findAll());
            }

            writeSqlExport(sqlExportFile);

            log.info("HabitFlow database exported to {} and {}", textExportFile.toAbsolutePath(), sqlExportFile.toAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to export database backup", e);
        }
    }

    private void writeSqlExport(Path exportFile) throws IOException {
        List<User> users = userRepository.findAll();
        List<Habit> habits = habitRepository.findAll();
        List<HabitLog> logs = habitLogRepository.findAll();
        List<Task> tasks = taskRepository.findAll();
        List<Note> notes = noteRepository.findAll();
        List<AIInteraction> interactions = aiInteractionRepository.findAll();

        try (BufferedWriter writer = Files.newBufferedWriter(exportFile, StandardCharsets.UTF_8)) {
            writer.write("-- HabitFlow SQL backup");
            writer.newLine();
            writer.write("-- Generated at " + LocalDateTime.now().format(SQL_TIMESTAMP_FORMAT));
            writer.newLine();
            writer.newLine();

            writer.write("DELETE FROM aiinteraction;");
            writer.newLine();
            writer.write("DELETE FROM habit_log;");
            writer.newLine();
            writer.write("DELETE FROM note;");
            writer.newLine();
            writer.write("DELETE FROM task;");
            writer.newLine();
            writer.write("DELETE FROM habit;");
            writer.newLine();
            writer.write("DELETE FROM users;");
            writer.newLine();
            writer.newLine();

            for (User user : users) {
                writer.write(String.format(
                    "INSERT INTO users (id, name, email, password, email_verified, active) VALUES (%d, %s, %s, %s, %s, %s);",
                    user.getId(),
                    sqlValue(user.getName()),
                    sqlValue(user.getEmail()),
                    sqlValue(user.getPassword()),
                    sqlBoolean(user.isEmailVerified()),
                    sqlBoolean(user.isActive())
                ));
                writer.newLine();
            }

            for (Habit habit : habits) {
                writer.write(String.format(
                    "INSERT INTO habit (id, name, frequency, streak, emoji, user_id) VALUES (%d, %s, %s, %s, %s, %s);",
                    habit.getId(),
                    sqlValue(habit.getName()),
                    sqlValue(habit.getFrequency()),
                    habit.getStreak() == null ? "NULL" : habit.getStreak().toString(),
                    sqlValue(habit.getEmoji()),
                    habit.getUser() == null ? "NULL" : habit.getUser().getId().toString()
                ));
                writer.newLine();
            }

            for (HabitLog logEntry : logs) {
                writer.write(String.format(
                    "INSERT INTO habit_log (id, habit_id, date, done) VALUES (%d, %s, DATE '%s', %s);",
                    logEntry.getId(),
                    logEntry.getHabit() == null ? "NULL" : logEntry.getHabit().getId().toString(),
                    logEntry.getDate(),
                    sqlBoolean(logEntry.isDone())
                ));
                writer.newLine();
            }

            for (Task task : tasks) {
                writer.write(String.format(
                    "INSERT INTO task (id, title, completed, user_id) VALUES (%d, %s, %s, %s);",
                    task.getId(),
                    sqlValue(task.getTitle()),
                    sqlBoolean(task.isCompleted()),
                    task.getUser() == null ? "NULL" : task.getUser().getId().toString()
                ));
                writer.newLine();
            }

            for (Note note : notes) {
                writer.write(String.format(
                    "INSERT INTO note (id, content, user_id) VALUES (%d, %s, %s);",
                    note.getId(),
                    sqlValue(note.getContent()),
                    note.getUser() == null ? "NULL" : note.getUser().getId().toString()
                ));
                writer.newLine();
            }

            for (AIInteraction interaction : interactions) {
                writer.write(String.format(
                    "INSERT INTO aiinteraction (id, user_id, input, response, created_at) VALUES (%d, %s, %s, %s, TIMESTAMP '%s');",
                    interaction.getId(),
                    interaction.getUser() == null ? "NULL" : interaction.getUser().getId().toString(),
                    sqlValue(interaction.getInput()),
                    sqlValue(interaction.getResponse()),
                    interaction.getCreatedAt() == null
                        ? LocalDateTime.now().format(SQL_TIMESTAMP_FORMAT)
                        : interaction.getCreatedAt().format(SQL_TIMESTAMP_FORMAT)
                ));
                writer.newLine();
            }
        }
    }

    private void writeUsers(BufferedWriter writer, List<User> users) throws IOException {
        writer.write("USERS:");
        writer.newLine();
        if (users.isEmpty()) {
            writer.write("(none)");
            writer.newLine();
        } else {
            for (User user : users) {
                writer.write(String.format(
                    "User[id=%d, name='%s', email='%s', verified=%s, active=%s]",
                    user.getId(),
                    safeText(user.getName()),
                    safeText(user.getEmail()),
                    user.isEmailVerified(),
                    user.isActive()
                ));
                writer.newLine();
            }
        }
        writer.newLine();
    }

    private void writeHabits(BufferedWriter writer, List<Habit> habits) throws IOException {
        writer.write("HABITS:");
        writer.newLine();
        if (habits.isEmpty()) {
            writer.write("(none)");
            writer.newLine();
        } else {
            for (Habit habit : habits) {
                writer.write(String.format(
                    "Habit[id=%d, userId=%s, name='%s', frequency='%s', streak=%s, emoji='%s']",
                    habit.getId(),
                    habit.getUser() == null ? "null" : habit.getUser().getId(),
                    safeText(habit.getName()),
                    safeText(habit.getFrequency()),
                    habit.getStreak(),
                    safeText(habit.getEmoji())
                ));
                writer.newLine();
            }
        }
        writer.newLine();
    }

    private void writeHabitLogs(BufferedWriter writer, List<HabitLog> logs) throws IOException {
        writer.write("HABIT LOGS:");
        writer.newLine();
        if (logs.isEmpty()) {
            writer.write("(none)");
            writer.newLine();
        } else {
            for (HabitLog logEntry : logs) {
                writer.write(String.format(
                    "HabitLog[id=%d, habitId=%s, date='%s', done=%s]",
                    logEntry.getId(),
                    logEntry.getHabit() == null ? "null" : logEntry.getHabit().getId(),
                    logEntry.getDate(),
                    logEntry.isDone()
                ));
                writer.newLine();
            }
        }
        writer.newLine();
    }

    private void writeTasks(BufferedWriter writer, List<Task> tasks) throws IOException {
        writer.write("TASKS:");
        writer.newLine();
        if (tasks.isEmpty()) {
            writer.write("(none)");
            writer.newLine();
        } else {
            for (Task task : tasks) {
                writer.write(String.format(
                    "Task[id=%d, userId=%s, title='%s', completed=%s]",
                    task.getId(),
                    task.getUser() == null ? "null" : task.getUser().getId(),
                    safeText(task.getTitle()),
                    task.isCompleted()
                ));
                writer.newLine();
            }
        }
        writer.newLine();
    }

    private void writeNotes(BufferedWriter writer, List<Note> notes) throws IOException {
        writer.write("NOTES:");
        writer.newLine();
        if (notes.isEmpty()) {
            writer.write("(none)");
            writer.newLine();
        } else {
            for (Note note : notes) {
                writer.write(String.format(
                    "Note[id=%d, userId=%s, content='%s']",
                    note.getId(),
                    note.getUser() == null ? "null" : note.getUser().getId(),
                    safeText(note.getContent())
                ));
                writer.newLine();
            }
        }
        writer.newLine();
    }

    private void writeAiInteractions(BufferedWriter writer, List<AIInteraction> interactions) throws IOException {
        writer.write("AI INTERACTIONS:");
        writer.newLine();
        if (interactions.isEmpty()) {
            writer.write("(none)");
            writer.newLine();
        } else {
            for (AIInteraction interaction : interactions) {
                writer.write(String.format(
                    "AIInteraction[id=%d, userId=%s, input='%s', response='%s', createdAt=%s]",
                    interaction.getId(),
                    interaction.getUser() == null ? "null" : interaction.getUser().getId(),
                    safeText(interaction.getInput()),
                    safeText(interaction.getResponse()),
                    interaction.getCreatedAt()
                ));
                writer.newLine();
            }
        }
        writer.newLine();
    }

    private String safeText(String value) {
        return value == null ? "" : value.replace("\n", " ").replace("\r", " ");
    }

    private String sqlValue(String value) {
        if (value == null) {
            return "NULL";
        }
        return "'" + value.replace("'", "''").replace("\n", " ").replace("\r", " ") + "'";
    }

    private String sqlBoolean(boolean value) {
        return value ? "TRUE" : "FALSE";
    }
}
