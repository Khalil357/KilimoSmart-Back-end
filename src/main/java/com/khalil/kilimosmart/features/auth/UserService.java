package com.khalil.kilimosmart.features.auth;

import com.khalil.kilimosmart.features.auth.dto.*;
import com.khalil.kilimosmart.shared.security.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final PhoneNumberNormalizer phoneNormalizer;

    public UserService(UserRepository userRepository,
                       JwtService jwtService,
                       BCryptPasswordEncoder passwordEncoder,
                       PhoneNumberNormalizer phoneNormalizer) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.phoneNormalizer = phoneNormalizer;
    }

    public ResponseEntity<AuthResponse> register(RegisterRequest request) {
        String normalizedPhone = phoneNormalizer.normalizeTanzaniaPhone(request.phoneNumber());
        String email = request.email();
        if ((email == null || email.isBlank()) && normalizedPhone != null) {
            email = normalizedPhone.replace("+", "") + "@kilimosmart.tz";
        }
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(AuthResponse.error("Email or Tanzanian phone number is required"));
        }
        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.badRequest().body(AuthResponse.error("Email already exists"));
        }
        if (normalizedPhone != null && userRepository.findByPhoneNumber(normalizedPhone).isPresent()) {
            return ResponseEntity.badRequest().body(AuthResponse.error("Phone number already registered"));
        }

        Role assignedRole = (request.role() != null && request.role().equalsIgnoreCase("EXPERT"))
                ? Role.ROLE_EXPERT
                : Role.ROLE_FARMER;

        User user = new User();
        user.setUsername(request.username() != null && !request.username().isBlank() ? request.username() : "Mkulima");
        user.setEmail(email);
        user.setPhoneNumber(normalizedPhone);
        user.setPreferredLanguage(request.preferredLanguage() != null && !request.preferredLanguage().isBlank()
                ? request.preferredLanguage() : "sw");
        user.setRegion(request.region() != null && !request.region().isBlank() ? request.region() : "Morogoro");
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(assignedRole);

        userRepository.save(user);

        String token = jwtService.generateToken(user);
        return ResponseEntity.ok(new AuthResponse("Registration successful", token, user.getUsername(),
                user.getRole(), user.getPreferredLanguage(), user.getRegion(), user.getPhoneNumber()));
    }

    public ResponseEntity<AuthResponse> login(LoginRequest request) {
        String identifier = request.email() != null ? request.email().trim() : "";
        Optional<User> userOpt = userRepository.findByEmail(identifier);
        if (userOpt.isEmpty()) {
            String normalizedPhone = phoneNormalizer.normalizeTanzaniaPhone(identifier);
            if (normalizedPhone != null) {
                userOpt = userRepository.findByPhoneNumber(normalizedPhone);
            }
        }

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (passwordEncoder.matches(request.password(), user.getPassword())) {
                String token = jwtService.generateToken(user);
                return ResponseEntity.ok(new AuthResponse("Login successful", token, user.getUsername(),
                        user.getRole(), user.getPreferredLanguage(), user.getRegion(), user.getPhoneNumber()));
            }
        }

        return ResponseEntity.status(401).body(AuthResponse.error("Invalid credentials"));
    }

    public User createUserWithRole(RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalArgumentException("Email already exists");
        }

        Role role;
        if (request.role() == null || request.role().isBlank()) {
            role = Role.ROLE_FARMER;
        } else {
            try {
                role = Role.valueOf("ROLE_" + request.role().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid role: " + request.role());
            }
        }

        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPhoneNumber(phoneNormalizer.normalizeTanzaniaPhone(request.phoneNumber()));
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);

        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        Long nonNullId = Objects.requireNonNull(id, "User id must not be null");
        if (!userRepository.existsById(nonNullId)) {
            throw new IllegalArgumentException("User not found");
        }
        userRepository.deleteById(nonNullId);
    }

    public User updateProfile(User currentUser, UpdateProfileRequest request) {
        Objects.requireNonNull(currentUser, "Current user must not be null");
        if (request.email() != null && !request.email().equals(currentUser.getEmail())) {
            if (userRepository.findByEmail(request.email()).isPresent()) {
                throw new IllegalArgumentException("Email already taken");
            }
            currentUser.setEmail(request.email());
        }
        if (request.username() != null) {
            currentUser.setUsername(request.username());
        }
        return userRepository.save(currentUser);
    }

    public void changePassword(User currentUser, ChangePasswordRequest request) {
        Objects.requireNonNull(currentUser, "Current user must not be null");
        if (!passwordEncoder.matches(request.oldPassword(), currentUser.getPassword())) {
            throw new IllegalArgumentException("Old password is incorrect");
        }
        currentUser.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(currentUser);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
}
