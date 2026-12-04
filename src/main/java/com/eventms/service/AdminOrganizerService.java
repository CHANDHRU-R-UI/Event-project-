package com.eventms.service;

import com.eventms.dto.request.AdminOrganizerUpdateRequest;
import com.eventms.dto.request.OrganizerRegisterRequest;
import com.eventms.dto.response.AdminOrganizerResponse;
import com.eventms.entity.User;
import com.eventms.entity.enums.Role;
import com.eventms.exception.BadRequestException;
import com.eventms.exception.ResourceNotFoundException;
import com.eventms.repository.AttendanceRepository;
import com.eventms.repository.EventRepository;
import com.eventms.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin-only service providing full CRUD operations over ROLE_ORGANIZER accounts.
 */
@Service
public class AdminOrganizerService {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final AttendanceRepository attendanceRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminOrganizerService(
            UserRepository userRepository,
            EventRepository eventRepository,
            AttendanceRepository attendanceRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.attendanceRepository = attendanceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<AdminOrganizerResponse> listOrganizers(String search) {
        String query = search == null ? "" : search.trim().toLowerCase();

        return userRepository.findByRoleOrderByCreatedAtDesc(Role.ROLE_ORGANIZER)
            .stream()
            .filter(u -> matchesSearch(u, query))
            .map(u -> AdminOrganizerResponse.fromEntity(u, eventRepository.countByCreatedById(u.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public AdminOrganizerResponse getOrganizerById(Long id) {
        User organizer = findOrganizerOrThrow(id);
        return AdminOrganizerResponse.fromEntity(organizer, eventRepository.countByCreatedById(id));
    }

    @Transactional
    public AdminOrganizerResponse createOrganizer(OrganizerRegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("An account with this email already exists.");
        }

        User organizer = new User(
            req.getName().trim(),
            normalizedEmail,
            passwordEncoder.encode(req.getPassword()),
            Role.ROLE_ORGANIZER
        );
        organizer.setOrganization(req.getOrganization().trim());
        organizer.setManagementId(req.getManagementId().trim());

        User saved = userRepository.save(organizer);
        return AdminOrganizerResponse.fromEntity(saved, 0L);
    }

    @Transactional
    public AdminOrganizerResponse updateOrganizer(Long id, AdminOrganizerUpdateRequest req) {
        User organizer = findOrganizerOrThrow(id);
        String normalizedEmail = req.getEmail().trim().toLowerCase();

        if (!organizer.getEmail().equalsIgnoreCase(normalizedEmail)
                && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("Another account already uses this email address.");
        }

        organizer.setName(req.getName().trim());
        organizer.setOrganization(req.getOrganization().trim());
        organizer.setManagementId(req.getManagementId().trim());
        organizer.setEmail(normalizedEmail);
        if (req.getEnabled() != null) {
            organizer.setEnabled(req.getEnabled());
        }

        if (req.getNewPassword() != null && !req.getNewPassword().isBlank()) {
            if (req.getNewPassword().length() < 8) {
                throw new BadRequestException("New password must be at least 8 characters long.");
            }
            organizer.setPassword(passwordEncoder.encode(req.getNewPassword()));
        }

        User updated = userRepository.save(organizer);
        long eventCount = eventRepository.countByCreatedById(updated.getId());
        return AdminOrganizerResponse.fromEntity(updated, eventCount);
    }

    @Transactional
    public AdminOrganizerResponse updateOrganizerStatus(Long id, boolean enabled) {
        User organizer = findOrganizerOrThrow(id);
        organizer.setEnabled(enabled);
        User updated = userRepository.save(organizer);
        long eventCount = eventRepository.countByCreatedById(updated.getId());
        return AdminOrganizerResponse.fromEntity(updated, eventCount);
    }

    @Transactional
    public void deleteOrganizer(Long id) {
        User organizer = findOrganizerOrThrow(id);

        long eventCount = eventRepository.countByCreatedById(id);
        long checkInCount = attendanceRepository.countByCheckedInById(id);
        if (eventCount > 0 || checkInCount > 0) {
            throw new BadRequestException(
                "Cannot delete organizer with existing events (" + eventCount
                    + ") or attendance check-ins (" + checkInCount
                    + "). Disable the account instead to revoke login access."
            );
        }

        userRepository.delete(organizer);
    }

    private User findOrganizerOrThrow(Long id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Organizer not found with ID: " + id));
        if (user.getRole() != Role.ROLE_ORGANIZER) {
            throw new BadRequestException("Only organizer accounts can be managed from this endpoint.");
        }
        return user;
    }

    private boolean matchesSearch(User u, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return containsIgnoreCase(u.getName(), query)
            || containsIgnoreCase(u.getEmail(), query)
            || containsIgnoreCase(u.getOrganization(), query)
            || containsIgnoreCase(u.getManagementId(), query);
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }
}
