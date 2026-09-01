package com.leatherfactoryerp.auth;

import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse login(String username, String password) {
        var user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new AuthException("Identifiants invalides.", 401));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new AuthException("Identifiants invalides.", 401);
        }
        if (!user.isActif()) {
            throw new AuthException("Votre compte n'est pas actif.", 403);
        }
        return UserResponse.from(user);
    }

    @Transactional
    public AppUser requireActiveUser(String username) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AuthException("Utilisateur introuvable.", 401));
        if (!user.isActif()) {
            throw new AuthException("Votre compte n'est plus actif.", 401);
        }
        return user;
    }

    @Transactional
    public UserResponse findByUsername(String username) {
        return UserResponse.from(requireActiveUser(username));
    }

    @Transactional
    public List<UserResponse> findUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.findByUsername(request.username().trim()).isPresent()) {
            throw new AuthException("Ce nom utilisateur existe déjà.", 409);
        }
        var user = new AppUser(
                request.username().trim(),
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                request.role(),
                request.cin().trim(),
                request.address() == null ? "" : request.address().trim(),
                request.phone().trim(),
                request.active()
        );
        userRepository.save(user);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        var user = userRepository.findById(id)
                .orElseThrow(() -> new AuthException("Utilisateur introuvable.", 404));
        boolean losesAdminAccess = user.getRole() == UserRole.ADMINISTRATEUR
                && (request.role() != UserRole.ADMINISTRATEUR || !request.active());
        if (losesAdminAccess) {
            requireAnotherActiveAdmin(user.getId());
        }
        user.updateDetails(
                request.address() == null ? "" : request.address().trim(),
                request.phone().trim(),
                request.role(),
                request.active()
        );
        userRepository.save(user);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfileByUsername(String username, UpdateProfileRequest request) {
        var user = requireActiveUser(username);
        user.updateProfile(
                request.address() == null ? "" : request.address().trim(),
                request.phone() == null ? "" : request.phone().trim());
        userRepository.save(user);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse setUserActive(UUID id, boolean active) {
        var user = userRepository.findById(id)
                .orElseThrow(() -> new AuthException("Utilisateur introuvable.", 404));
        if (!active && UserRole.ADMINISTRATEUR == user.getRole()) {
            requireAnotherActiveAdmin(user.getId());
        }
        user.setActive(active);
        userRepository.save(user);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changePassword(UUID id, String newPassword) {
        var user = userRepository.findById(id)
                .orElseThrow(() -> new AuthException("Utilisateur introuvable.", 404));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeOwnPassword(String username, String currentPassword, String newPassword) {
        var user = requireActiveUser(username);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new AuthException("Mot de passe actuel incorrect.", 400);
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return UserResponse.from(user);
    }

    private void requireAnotherActiveAdmin(UUID excludedId) {
        boolean anotherAdminRemains = userRepository.findAll().stream()
                .anyMatch(u -> UserRole.ADMINISTRATEUR == u.getRole() && u.isActif() && !u.getId().equals(excludedId));
        if (!anotherAdminRemains) {
            throw new IllegalArgumentException("Le dernier administrateur actif ne peut être ni désactivé ni rétrogradé.");
        }
    }
}
