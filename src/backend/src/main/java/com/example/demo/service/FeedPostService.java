package com.example.demo.service;

import com.example.demo.exception.ApplicationException;
import com.example.demo.model.EmployerUser;
import com.example.demo.model.FeedPost;
import com.example.demo.model.PersonUser;
import com.example.demo.repository.EmployerUserRepository;
import com.example.demo.repository.FeedPostRepository;
import com.example.demo.repository.PersonUserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// Posts on the home feed: listing the newest ones with their author's name, creating
// a post as the signed-in user, and deleting your own
@Service
public class FeedPostService {

    public static final String JOB_SEEKER = "Job Seeker";
    public static final String RECRUITER = "Recruiter";

    static final int MAX_BODY = 2000;
    static final int MAX_IMAGE_CHARS = 2_000_000;
    static final int PAGE_SIZE = 30;

    // Only a base64 image data URL, so the stored value can never be a script or a link
    private static final Pattern IMAGE_DATA_URL =
            Pattern.compile("^data:image/(png|jpeg|gif|webp);base64,[A-Za-z0-9+/]+={0,2}$");

    private final FeedPostRepository posts;
    private final PersonUserRepository personUsers;
    private final EmployerUserRepository employerUsers;

    public FeedPostService(FeedPostRepository posts, PersonUserRepository personUsers,
                           EmployerUserRepository employerUsers) {
        this.posts = posts;
        this.personUsers = personUsers;
        this.employerUsers = employerUsers;
    }

    public record EventInfo(String title, String when) {
    }

    public record PostResponse(Long id, String authorName, String authorHeadline, String authorRole,
                               boolean mine, String text, String image, boolean jobLead,
                               EventInfo event, Instant createdAt) {
    }

    @Transactional(readOnly = true)
    public List<PostResponse> list(String role, Integer userId) {
        List<FeedPost> page = posts.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(0, PAGE_SIZE));
        Map<Integer, PersonUser> people = byId(personUsers.findAllById(idsFor(page, JOB_SEEKER)), PersonUser::getId);
        Map<Integer, EmployerUser> employers = byId(employerUsers.findAllById(idsFor(page, RECRUITER)), EmployerUser::getId);
        return page.stream().map(p -> toResponse(p, role, userId, people, employers)).toList();
    }

    @Transactional
    public PostResponse create(String role, Integer userId, String text, String image, boolean jobLead) {
        String body = text == null ? "" : text.strip();
        if (body.isEmpty()) {
            throw new ApplicationException("Write something before posting.");
        }
        if (body.length() > MAX_BODY) {
            throw new ApplicationException("Posts can be at most " + MAX_BODY + " characters.");
        }
        String imageData = image == null || image.isBlank() ? null : image.strip();
        if (imageData != null && (imageData.length() > MAX_IMAGE_CHARS || !IMAGE_DATA_URL.matcher(imageData).matches())) {
            throw new ApplicationException("The photo must be a PNG, JPEG, GIF or WebP image under about 1.5 MB.");
        }
        FeedPost saved = posts.save(new FeedPost(role, userId, body, imageData, jobLead));
        return toResponse(saved, role, userId,
                byId(personUsers.findAllById(idsFor(List.of(saved), JOB_SEEKER)), PersonUser::getId),
                byId(employerUsers.findAllById(idsFor(List.of(saved), RECRUITER)), EmployerUser::getId));
    }

    @Transactional
    public void delete(String role, Integer userId, Long postId) {
        FeedPost post = posts.findById(postId)
                .orElseThrow(() -> new ApplicationException(HttpStatus.NOT_FOUND, "That post doesn't exist."));
        if (!post.getAuthorRole().equals(role) || !post.getAuthorId().equals(userId)) {
            throw new ApplicationException(HttpStatus.FORBIDDEN, "You can only delete your own posts.");
        }
        posts.delete(post);
    }

    private static PostResponse toResponse(FeedPost p, String role, Integer userId,
                                           Map<Integer, PersonUser> people, Map<Integer, EmployerUser> employers) {
        String name;
        String headline;
        if (JOB_SEEKER.equals(p.getAuthorRole())) {
            PersonUser person = people.get(p.getAuthorId());
            name = person == null ? "CareerConnect member" : fullName(person.getName(), person.getSurname());
            headline = person == null || isBlank(person.getHeadline()) ? "Job seeker" : person.getHeadline();
        } else {
            EmployerUser employer = employers.get(p.getAuthorId());
            name = employer == null ? "CareerConnect recruiter"
                    : fullName(employer.getRecruiterName(), employer.getRecruiterSurname());
            headline = employer == null || isBlank(employer.getCompanyName()) ? "Recruiter"
                    : "Recruiter at " + employer.getCompanyName();
        }
        EventInfo event = isBlank(p.getEventTitle()) ? null : new EventInfo(p.getEventTitle(), p.getEventWhen());
        boolean mine = p.getAuthorRole().equals(role) && p.getAuthorId().equals(userId);
        return new PostResponse(p.getId(), name, headline, p.getAuthorRole(), mine, p.getBody(),
                p.getImageData(), p.isJobLead(), event, p.getCreatedAt());
    }

    private static Set<Integer> idsFor(List<FeedPost> page, String role) {
        return page.stream().filter(p -> role.equals(p.getAuthorRole()))
                .map(FeedPost::getAuthorId).collect(Collectors.toSet());
    }

    private static <T> Map<Integer, T> byId(List<T> users, Function<T, Integer> id) {
        return users.stream().collect(Collectors.toMap(id, Function.identity(), (a, b) -> a));
    }

    private static String fullName(String first, String last) {
        return ((first == null ? "" : first) + " " + (last == null ? "" : last)).strip();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
