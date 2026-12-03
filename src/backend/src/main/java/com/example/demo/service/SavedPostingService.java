package com.example.demo.service;

import com.example.demo.exception.ApplicationException;
import com.example.demo.model.JobPosting;
import com.example.demo.repository.JobPostingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SavedPostingService {

    private final JdbcTemplate jdbc;
    private final JobPostingRepository postings;
    private final DeadlineReminderService deadlineReminders;

    public SavedPostingService(JdbcTemplate jdbc, JobPostingRepository postings,
                               DeadlineReminderService deadlineReminders) {
        this.jdbc = jdbc;
        this.postings = postings;
        this.deadlineReminders = deadlineReminders;
    }

    @Transactional(readOnly = true)
    public List<Integer> findSavedPostIds(Integer personId) {
        return jdbc.queryForList(
                "SELECT DISTINCT post_id FROM fav_postings WHERE person_id = ? AND status = TRUE ORDER BY post_id",
                Integer.class,
                personId);
    }

    @Transactional
    public void save(Integer personId, Integer postId) {
        JobPosting posting = postings.findById(postId)
                .filter(job -> job.isAcceptingApplications(LocalDate.now()))
                .orElseThrow(() -> new ApplicationException(HttpStatus.NOT_FOUND, "Job posting not found."));
        jdbc.update("""
                INSERT INTO fav_postings (person_id, post_id, status)
                SELECT ?, ?, TRUE
                WHERE NOT EXISTS (
                    SELECT 1 FROM fav_postings
                    WHERE person_id = ? AND post_id = ? AND status = TRUE
                )
                """, personId, posting.getId(), personId, posting.getId());
        deadlineReminders.createUpcomingDeadlineReminders();
    }

    @Transactional
    public void remove(Integer personId, Integer postId) {
        jdbc.update("DELETE FROM fav_postings WHERE person_id = ? AND post_id = ?", personId, postId);
    }
}
