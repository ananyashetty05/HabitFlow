package com.habitflow.service;

import com.habitflow.entity.Habit;
import com.habitflow.entity.User;
import com.habitflow.repository.HabitRepository;
import com.habitflow.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class HabitService {
    @Autowired private HabitRepository habitRepository;
    @Autowired private UserRepository userRepository;

    public Habit createHabit(String email, Habit habit) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        habit.setUser(user);
        habit.setStreak(0);
        return habitRepository.save(habit);
    }

    public List<Habit> getHabits(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return habitRepository.findByUserId(user.getId());
    }

    public Habit updateHabit(String email, Long habitId, Habit update) {
        Habit habit = habitRepository.findById(habitId).orElseThrow();
        validateOwnership(email, habit.getUser());
        habit.setName(update.getName());
        habit.setFrequency(update.getFrequency());
        habit.setEmoji(update.getEmoji());
        if (update.getStreak() != null) {
            habit.setStreak(update.getStreak());
        }
        return habitRepository.save(habit);
    }

    private void validateOwnership(String email, User user) {
        if (user == null || !user.getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this habit");
        }
    }
}
