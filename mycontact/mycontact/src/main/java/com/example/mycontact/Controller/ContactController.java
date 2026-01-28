package com.example.mycontact.Controller;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.mycontact.Security.JwtUtil;
import com.example.mycontact.entity.Contact;
import com.example.mycontact.entity.User;
import com.example.mycontact.repository.ContactRepository;
import com.example.mycontact.repository.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;


@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private static final Logger logger =
            LoggerFactory.getLogger(ContactController.class);

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    // ================= ADD CONTACT =================
    @PostMapping
    public ResponseEntity<?> addContact(
            @Valid @RequestBody Contact contact,
            HttpServletRequest request) {

        try {
            logger.info("ADD CONTACT API CALLED");

            User user = getLoggedInUser(request);
            logger.info("Logged-in user: {}", user.getEmail());

            contact.setUser(user);
            contactRepository.save(contact);

            logger.info("Contact saved successfully: {}", contact.getName());

            return ResponseEntity.ok(contact);

        } catch (Exception e) {
            logger.error("Error while adding contact", e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Error adding contact: " + e.getMessage());
        }
    }

    // ================= LIST CONTACTS =================
    @GetMapping
    public ResponseEntity<?> getContacts(HttpServletRequest request) {

        try {
            logger.info("GET CONTACTS API CALLED");

            User user = getLoggedInUser(request);
            logger.info("Fetching contacts for user: {}", user.getEmail());

            List<Contact> contacts = contactRepository.findByUser(user);

            logger.info("Total contacts found: {}", contacts.size());

            return ResponseEntity.ok(contacts);

        } catch (Exception e) {
            logger.error("Error fetching contacts", e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Error fetching contacts: " + e.getMessage());
        }
    }

    // ================= UPDATE CONTACT =================
    @PutMapping("/{id}")
    public ResponseEntity<?> updateContact(
            @PathVariable Long id,
            @Valid @RequestBody Contact updatedContact,
            HttpServletRequest request) {

        try {
            logger.info("UPDATE CONTACT API CALLED for ID: {}", id);

            User user = getLoggedInUser(request);

            Optional<Contact> contactOpt = contactRepository.findById(id);

            if (contactOpt.isEmpty()) {
                logger.warn("Contact not found with ID: {}", id);
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Contact not found");
            }

            Contact contact = contactOpt.get();

            if (!contact.getUser().getId().equals(user.getId())) {
                logger.warn("Unauthorized update attempt by {}", user.getEmail());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Access denied");
            }

            contact.setName(updatedContact.getName());
            contact.setPhone(updatedContact.getPhone());
            contact.setEmail(updatedContact.getEmail());

            contactRepository.save(contact);

            logger.info("Contact updated successfully");

            return ResponseEntity.ok(contact);

        } catch (Exception e) {
            logger.error("Error updating contact", e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Error updating contact: " + e.getMessage());
        }
    }

    // ================= DELETE CONTACT =================
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteContact(
            @PathVariable Long id,
            HttpServletRequest request) {

        try {
            logger.info("DELETE CONTACT API CALLED for ID: {}", id);

            User user = getLoggedInUser(request);

            Optional<Contact> contactOpt = contactRepository.findById(id);

            if (contactOpt.isEmpty()) {
                logger.warn("Contact not found with ID: {}", id);
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Contact not found");
            }

            Contact contact = contactOpt.get();

            if (!contact.getUser().getId().equals(user.getId())) {
                logger.warn("Unauthorized delete attempt by {}", user.getEmail());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Access denied");
            }

            contactRepository.delete(contact);

            logger.info("Contact deleted successfully");

            return ResponseEntity.ok("Contact deleted successfully");

        } catch (Exception e) {
            logger.error("Error deleting contact", e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Error deleting contact: " + e.getMessage());
        }
    }

    // ================= HELPER METHOD =================
    private User getLoggedInUser(HttpServletRequest request) {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.error("Authorization header missing or invalid");
            throw new RuntimeException("Authorization header missing");
        }

        String token = authHeader.substring(7);
        logger.info("JWT token extracted");

        String email = jwtUtil.extractEmail(token);
        logger.info("Email extracted from token: {}", email);

        return userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    logger.error("User not found for email: {}", email);
                    return new RuntimeException("User not found");
                });
    }
}
