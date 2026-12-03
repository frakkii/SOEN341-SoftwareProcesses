package com.example.demo.controller;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.model.EmployerUser;
import com.example.demo.model.PersonUser;
import com.example.demo.repository.EmployerUserRepository;
import com.example.demo.repository.PersonUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String JOB_SEEKER = "Job Seeker";
    private static final String RECRUITER = "Recruiter";

    // Session attributes that identify the logged-in user to the other controllers
    public static final String SESSION_USER_ID = "userId";
    public static final String SESSION_ROLE = "role";

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9 ().-]{7,20}$");

    private static final String HASH_PREFIX = "{pbkdf2}";
    private final Pbkdf2PasswordEncoder passwordEncoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    private final PersonUserRepository personUsers;
    private final EmployerUserRepository employerUsers;

    public AuthController(PersonUserRepository personUsers, EmployerUserRepository employerUsers) {
        this.personUsers = personUsers;
        this.employerUsers = employerUsers;
    }

    // A form field together with the column size it has to fit in
    private record Field(String label, String value, int maxLength) {
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {

        String role = request.role() == null ? JOB_SEEKER : request.role();

        if (!JOB_SEEKER.equals(role) && !RECRUITER.equals(role)) {
            return badRequest("Role must be Job Seeker or Recruiter");
        }

        List<Field> fields = new ArrayList<>(List.of(
                new Field("First name", request.name(), 255),
                new Field("Last name", request.surname(), 255),
                new Field("Email", request.email(), 255),
                new Field("Password", request.password(), 255),
                new Field("Phone", request.phone(), 20),
                new Field("Address", request.address(), 50),
                new Field("City", request.city(), 50),
                new Field("Province/State", request.provinceState(), 50),
                new Field("Country", request.country(), 50),
                new Field("Postal/ZIP code", request.postalCodeZip(), 15)
        ));
        if (RECRUITER.equals(role)) {
            fields.add(new Field("Company name", request.companyName(), 255));
        }

        List<String> missing = fields.stream()
                .filter(field -> isBlank(field.value()))
                .map(Field::label)
                .toList();

        if (!missing.isEmpty()) {
            return badRequest("Missing required fields: " + String.join(", ", missing));
        }

        String email = request.email().toLowerCase(Locale.ROOT).trim();

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return badRequest("Email address is not valid");
        }

        for (Field field : fields) {
            if (field.value().length() > field.maxLength()) {
                return badRequest(field.label() + " must be at most " + field.maxLength() + " characters");
            }
        }

        String phone = request.phone().trim();

        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return badRequest("Phone number is not valid");
        }

        // Job seekers and recruiters live in separate tables, but an email may only
        // belong to one account so that login knows which one to use
        if (personUsers.existsByEmailIgnoreCase(email) || employerUsers.existsByEmailIgnoreCase(email)) {
            return userAlreadyExists();
        }

        // Store a salted password hash, not the original password.
        String password = hashPassword(request.password());

        // The unique constraint on email also covers concurrent registrations
        try {
            if (RECRUITER.equals(role)) {
                employerUsers.saveAndFlush(new EmployerUser(
                        email,
                        request.name().trim(),
                        request.surname().trim(),
                        request.companyName().trim(),
                        request.country().trim(),
                        request.provinceState().trim(),
                        request.city().trim(),
                        request.address().trim(),
                        request.postalCodeZip().trim(),
                        phone,
                        password
                ));
            } else {
                personUsers.saveAndFlush(new PersonUser(
                        email,
                        request.name().trim(),
                        request.surname().trim(),
                        request.country().trim(),
                        request.provinceState().trim(),
                        request.city().trim(),
                        request.address().trim(),
                        request.postalCodeZip().trim(),
                        phone,
                        password
                ));
            }
        } catch (DataIntegrityViolationException e) {
            return userAlreadyExists();
        }

        return ResponseEntity.ok(
                Map.of(
                        "message", "Account created successfully",
                        "email", email
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {

        if (isBlank(request.email()) || isBlank(request.password())) {
            return badRequest("Email and password are required");
        }

        String email = request.email().toLowerCase(Locale.ROOT).trim();

        Optional<PersonUser> person = personUsers.findByEmailIgnoreCase(email);
        if (person.isPresent()) {
            PersonUser user = person.get();
            if (!passwordMatches(request.password(), user.getPassword())) {
                return invalidCredentials();
            }
            if (!user.getPassword().startsWith(HASH_PREFIX)) {
                user.setPassword(hashPassword(request.password()));
                personUsers.save(user);
            }
            return loginSuccess(httpRequest, user.getId(), user.getName(), user.getSurname(), user.getEmail(), JOB_SEEKER);
        }

        Optional<EmployerUser> employer = employerUsers.findByEmailIgnoreCase(email);
        if (employer.isPresent()) {
            EmployerUser user = employer.get();
            if (!passwordMatches(request.password(), user.getPassword())) {
                return invalidCredentials();
            }
            if (!user.getPassword().startsWith(HASH_PREFIX)) {
                user.setPassword(hashPassword(request.password()));
                employerUsers.save(user);
            }
            return loginSuccess(httpRequest, user.getId(), user.getRecruiterName(), user.getRecruiterSurname(), user.getEmail(), RECRUITER);
        }

        return invalidCredentials();
    }

    // Lets the pages check that the server still has a session for this browser
    // (the browser's localStorage can outlive the server session, e.g. after a restart).
    @GetMapping("/me")
    public ResponseEntity<?> me(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        Integer id = session == null ? null : (Integer) session.getAttribute(SESSION_USER_ID);
        String role = session == null ? null : (String) session.getAttribute(SESSION_ROLE);
        if (id == null || role == null) {
            return ResponseEntity.status(401).body(Map.of("message", "User is not logged in"));
        }
        if (RECRUITER.equals(role)) {
            return employerUsers.findById(id)
                    .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                            "role", role, "name", u.getRecruiterName(), "surname", u.getRecruiterSurname(),
                            "email", u.getEmail(), "companyName", u.getCompanyName())))
                    .orElseGet(() -> ResponseEntity.status(401).body(Map.of("message", "User is not logged in")));
        }
        return personUsers.findById(id)
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                        "role", role, "name", u.getName(), "surname", u.getSurname(), "email", u.getEmail())))
                .orElseGet(() -> ResponseEntity.status(401).body(Map.of("message", "User is not logged in")));
    }

    // Ends the session so the other controllers treat the browser as logged out.
    // Succeeds even when nobody is logged in, so the logout button always works.
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    private static ResponseEntity<?> loginSuccess(HttpServletRequest httpRequest, Integer id, String name,
                                                  String surname, String email, String role) {
        // Start a fresh session so an earlier user's session id can't be reused
        HttpSession oldSession = httpRequest.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(SESSION_USER_ID, id);
        session.setAttribute(SESSION_ROLE, role);

        return ResponseEntity.ok(
                Map.of(
                        "message", "Login successful",
                        "name", name,
                        "surname", surname,
                        "email", email,
                        "role", role
                )
        );
    }

    private String hashPassword(String password) {
        return HASH_PREFIX + passwordEncoder.encode(password);
    }

    private boolean passwordMatches(String raw, String stored) {
        if (stored.startsWith(HASH_PREFIX)) {
            try {
                return passwordEncoder.matches(raw, stored.substring(HASH_PREFIX.length()));
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        // Older accounts are upgraded after a successful login.
        return stored.equals(raw);
    }

    private static ResponseEntity<?> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    private static ResponseEntity<?> userAlreadyExists() {
        return ResponseEntity.status(409).body(Map.of("message", "User already exists"));
    }

    private static ResponseEntity<?> invalidCredentials() {
        return ResponseEntity.status(401).body(Map.of("message", "Invalid email or password"));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}