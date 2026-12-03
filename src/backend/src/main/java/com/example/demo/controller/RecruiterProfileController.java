package com.example.demo.controller;

import com.example.demo.exception.ApplicationException;
import com.example.demo.model.EmployerUser;
import com.example.demo.repository.EmployerUserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/recruiter/profile")
public class RecruiterProfileController {
    private final EmployerUserRepository employers;

    public RecruiterProfileController(EmployerUserRepository employers) {
        this.employers = employers;
    }

    public record ProfileRequest(String name, String surname, String companyName,
                                 String city, String provinceState, String country) {}

    @GetMapping
    public Map<String, String> getProfile(HttpSession session) {
        return response(currentRecruiter(session));
    }

    @PutMapping
    public Map<String, String> updateProfile(@RequestBody(required = false) ProfileRequest request,
                                              HttpSession session) {
        EmployerUser user = currentRecruiter(session);
        if (request == null) {
            throw new ApplicationException("Profile details are required.");
        }
        user.updateProfile(required("First name", request.name(), 255),
                required("Last name", request.surname(), 255),
                required("Company name", request.companyName(), 255),
                required("City", request.city(), 50),
                required("Province/State", request.provinceState(), 50),
                required("Country", request.country(), 50));
        return response(employers.save(user));
    }

    private EmployerUser currentRecruiter(HttpSession session) {
        Integer id = (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
        if (id == null) {
            throw new ApplicationException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }
        if (!"Recruiter".equals(session.getAttribute(AuthController.SESSION_ROLE))) {
            throw new ApplicationException(HttpStatus.FORBIDDEN, "Only recruiters can edit this profile.");
        }
        return employers.findById(id).orElseThrow(() ->
                new ApplicationException(HttpStatus.UNAUTHORIZED, "Please sign in first."));
    }

    private static String required(String label, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ApplicationException(label + " can't be empty.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ApplicationException(label + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    private static Map<String, String> response(EmployerUser user) {
        return Map.of("name", user.getRecruiterName(), "surname", user.getRecruiterSurname(),
                "email", user.getEmail(), "companyName", user.getCompanyName(),
                "city", user.getCity(), "provinceState", user.getProvinceState(), "country", user.getCountry());
    }
}
