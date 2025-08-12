package com.swajyot.log.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.swajyot.log.LogApplication;
import com.swajyot.log.dto.UserCreateDTO;
import com.swajyot.log.dto.UserUpdateDTO;
import com.swajyot.log.model.User;
import com.swajyot.log.service.UserService;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class UserController {

    private final LogApplication logApplication;
    
    private final UserService userService;

//    UserController(LogApplication logApplication,UserService userService) {
//        this.logApplication = logApplication;
//		this.userService = userService;
//    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/role/{role}")
    public ResponseEntity<List<User>> getUsersByRole(@PathVariable String role) {
        try {
            User.Role userRole = User.Role.valueOf(role.toUpperCase());
            return ResponseEntity.ok(userService.getUsersByRole(userRole));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/active")
    public ResponseEntity<List<User>> getActiveUsers() {
        return ResponseEntity.ok(userService.getActiveUsers());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createUser(@RequestBody UserCreateDTO userDTO) {
        try {
            User createdUser = userService.createUser(userDTO);
            return new ResponseEntity<>(createdUser, HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error creating user: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody UserUpdateDTO userDTO) {
        try {
            User updatedUser = userService.updateUser(id, userDTO);
            return ResponseEntity.ok(updatedUser);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error updating user: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/toggle-active")
    public ResponseEntity<User> toggleUserActive(@PathVariable Long id) {
        return ResponseEntity.ok(userService.toggleUserActive(id));
    }

    @PostMapping("/login")
    public ResponseEntity<User> login(@RequestParam String username, @RequestParam String password) {
        try {
        	System.out.println(username + password);
            return ResponseEntity.ok(userService.authenticate(username, password));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // Signature endpoints
    @PostMapping("/{id}/signature")
    public ResponseEntity<?> uploadSignature(@PathVariable Long id, @RequestParam("signature") MultipartFile file) {
        try {
            String signaturePath = userService.saveSignature(id, file);
            return ResponseEntity.ok().body("{\"signaturePath\":\"" + signaturePath + "\"}");
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error uploading signature: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/signature")
    public ResponseEntity<Resource> getSignature(@PathVariable Long id) {
        try {
            User user = userService.getUserById(id);
            if (user.getSignaturePath() == null) {
                return ResponseEntity.notFound().build();
            }

            Path signaturePath = Paths.get("src/main/resources/static/signatures/" + user.getSignaturePath());
            Resource resource = new UrlResource(signaturePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                String contentType = getContentType(user.getSignaturePath());
                return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + user.getSignaturePath() + "\"")
                    .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{id}/signature")
    public ResponseEntity<Void> deleteSignature(@PathVariable Long id) {
        try {
            userService.deleteSignature(id);
            return ResponseEntity.noContent().build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Profile photo endpoints
    @PostMapping("/{id}/profile-photo")
    public ResponseEntity<?> uploadProfilePhoto(@PathVariable Long id, @RequestParam("profilePhoto") MultipartFile file) {
        try {
            String profilePhotoPath = userService.saveProfilePhoto(id, file);
            return ResponseEntity.ok().body("{\"profilePhotoPath\":\"" + profilePhotoPath + "\"}");
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error uploading profile photo: " + e.getMessage());
        }
    }

//    @GetMapping("/{id}/profile-photo")
//    public ResponseEntity<Resource> getProfilePhoto(@PathVariable Long id) {
//        try {
//            User user = userService.getUserById(id);
//            if (user.getProfilePhotoPath() == null) {
//                return ResponseEntity.notFound().build();
//            }
//
//            Path profilePhotoPath = Paths.get("src/main/resources/static/profile-photos/" + user.getProfilePhotoPath());
//            Resource resource = new UrlResource(profilePhotoPath.toUri());
//
//            if (resource.exists() && resource.isReadable()) {
//                String contentType = getContentType(user.getProfilePhotoPath());
//                return ResponseEntity.ok()
//                    .contentType(MediaType.parseMediaType(contentType))
//                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + user.getProfilePhotoPath() + "\"")
//                    .body(resource);
//            } else {
//                return ResponseEntity.notFound().build();
//            }
//        } catch (MalformedURLException e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
//        }
//    }
    @GetMapping("/{id}/profile-photo")
    public ResponseEntity<?> getProfilePhoto(@PathVariable Long id) {
        try {
            User user = userService.getUserById(id);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "User not found with ID: " + id));
            }

            if (user.getProfilePhotoPath() == null || user.getProfilePhotoPath().isBlank()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Profile photo not uploaded for user: " + user.getFirstName() + " " + user.getLastName()));
            }

            Path profilePhotoPath = Paths.get("src/main/resources/static/profile-photos/" + user.getProfilePhotoPath());
            Resource resource = new UrlResource(profilePhotoPath.toUri());

            if (resource.exists() && resource.isReadable()) {
                String contentType = getContentType(user.getProfilePhotoPath());
                return ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(contentType))
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + user.getProfilePhotoPath() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Profile photo file not found or unreadable on the server."));
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Error retrieving profile photo: " + e.getMessage()));
        }
    }


    @DeleteMapping("/{id}/profile-photo")
    public ResponseEntity<Void> deleteProfilePhoto(@PathVariable Long id) {
        try {
            userService.deleteProfilePhoto(id);
            return ResponseEntity.noContent().build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Helper method to determine content type based on file extension
    private String getContentType(String fileName) {
        if (fileName.toLowerCase().endsWith(".png")) {
            return "image/png";
        } else if (fileName.toLowerCase().endsWith(".jpg") || fileName.toLowerCase().endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (fileName.toLowerCase().endsWith(".gif")) {
            return "image/gif";
        } else {
            return "application/octet-stream";
        }
    }
    
    
    @GetMapping("/signature")
    public ResponseEntity<?> getSignatureByFullName(
            @RequestParam String firstName,
            @RequestParam String lastName) {
        try {
            User user = userService.getUserByFullName(firstName.trim(), lastName.trim());
            if (user == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "User not found with given name: " + firstName + " " + lastName));
            }

            if (user.getSignaturePath() == null || user.getSignaturePath().isBlank()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Signature not uploaded for user: " + firstName + " " + lastName));
            }

            Path signaturePath = Paths.get("src/main/resources/static/signatures/" + user.getSignaturePath());
            Resource resource = new UrlResource(signaturePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                String contentType = getContentType(user.getSignaturePath());
                return ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(contentType))
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + user.getSignaturePath() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Signature file not found or unreadable on the server."));
            }

        } catch (MalformedURLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Error retrieving signature: " + e.getMessage()));
        }
    }

}