package com.example.demo.controller;

import com.example.demo.exception.ApplicationException;
import com.example.demo.service.FeedPostService;
import com.example.demo.service.FeedPostService.PostResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Home feed posts: GET the newest ones, POST a new one, DELETE your own.
// Any signed-in job seeker or recruiter can read and post.
@RestController
@RequestMapping("/api/posts")
public class FeedPostController {

    private final FeedPostService feedPosts;

    public FeedPostController(FeedPostService feedPosts) {
        this.feedPosts = feedPosts;
    }

    public record NewPost(String text, String image, Boolean jobLead) {
    }

    @GetMapping
    public List<PostResponse> list(HttpSession session) {
        Author author = author(session);
        return feedPosts.list(author.role(), author.id());
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(@RequestBody NewPost post, HttpSession session) {
        Author author = author(session);
        PostResponse created = feedPosts.create(author.role(), author.id(), post.text(), post.image(),
                Boolean.TRUE.equals(post.jobLead()));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, HttpSession session) {
        Author author = author(session);
        feedPosts.delete(author.role(), author.id(), id);
        return ResponseEntity.noContent().build();
    }

    private static Author author(HttpSession session) {
        Integer userId = (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
        if (userId == null) {
            throw new ApplicationException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }
        String role = (String) session.getAttribute(AuthController.SESSION_ROLE);
        if (!FeedPostService.JOB_SEEKER.equals(role) && !FeedPostService.RECRUITER.equals(role)) {
            throw new ApplicationException(HttpStatus.FORBIDDEN, "Unsupported account role.");
        }
        return new Author(role, userId);
    }

    private record Author(String role, Integer id) {
    }
}
