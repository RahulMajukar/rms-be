package com.swajyot.log.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import com.swajyot.log.dto.UserCreateDTO;
import com.swajyot.log.dto.UserUpdateDTO;
import com.swajyot.log.model.User;
import com.swajyot.log.repository.UserRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    
    private final UserRepository userRepository;
    private static final String SIGNATURE_UPLOAD_DIR = "src/main/resources/static/signatures/";
    private static final String PROFILE_PHOTO_UPLOAD_DIR = "src/main/resources/static/profile-photos/";

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    public List<User> getUsersByRole(User.Role role) {
        return userRepository.findByRole(role);
    }

    public List<User> getActiveUsers() {
        return userRepository.findByActive(true);
    }

    @Transactional
    public User createUser(UserCreateDTO userDTO) throws IOException {
        User user = new User();
        
        // Set basic fields
        user.setNamePrefix(userDTO.getNamePrefix());
        user.setFirstName(userDTO.getFirstName());
        user.setLastName(userDTO.getLastName());
        user.setEmail(userDTO.getEmail());
        user.setPhone(userDTO.getPhone());
        user.setDateOfBirth(userDTO.getDateOfBirth());
        user.setPassword(userDTO.getPassword());
        user.setRole(User.Role.valueOf(userDTO.getRole().toUpperCase()));
        user.setActive(userDTO.getStatus() != null ? userDTO.getStatus() : true);
        
        // Set gender if provided
        if (StringUtils.hasText(userDTO.getGender())) {
            user.setGender(User.Gender.valueOf(userDTO.getGender().toUpperCase()));
        }
        
        // Set username - use provided or generate one
        if (StringUtils.hasText(userDTO.getUserName())) {
            user.setUsername(userDTO.getUserName());
        }
        // If username is not provided, it will be generated in the @PrePersist method

        // Handle signature if provided
        if (StringUtils.hasText(userDTO.getSignature())) {
            String signaturePath = saveBase64Signature(userDTO.getSignature(), null);
            user.setSignaturePath(signaturePath);
        }

        // Handle profile photo if provided
        if (StringUtils.hasText(userDTO.getProfilePhoto())) {
            String profilePhotoPath = saveBase64ProfilePhoto(userDTO.getProfilePhoto(), null);
            user.setProfilePhotoPath(profilePhotoPath);
        }

        return userRepository.save(user);
    }

    @Transactional
    public User updateUser(Long id, UserUpdateDTO userDTO) throws IOException {
        User existingUser = getUserById(id);
        
        // Update basic fields
        existingUser.setNamePrefix(userDTO.getNamePrefix());
        existingUser.setFirstName(userDTO.getFirstName());
        existingUser.setLastName(userDTO.getLastName());
        existingUser.setEmail(userDTO.getEmail());
        existingUser.setPhone(userDTO.getPhone());
        existingUser.setDateOfBirth(userDTO.getDateOfBirth());
        existingUser.setRole(User.Role.valueOf(userDTO.getRole().toUpperCase()));
        existingUser.setActive(userDTO.getStatus() != null ? userDTO.getStatus() : true);
        
        // Update gender if provided
        if (StringUtils.hasText(userDTO.getGender())) {
            existingUser.setGender(User.Gender.valueOf(userDTO.getGender().toUpperCase()));
        }
        
        // Update username if provided
        if (StringUtils.hasText(userDTO.getUserName())) {
            existingUser.setUsername(userDTO.getUserName());
        }

        // Handle signature update
        if (StringUtils.hasText(userDTO.getSignature())) {
            // Delete old signature if exists
            if (existingUser.getSignaturePath() != null) {
                deleteSignatureFile(existingUser.getSignaturePath());
            }
            // Save new signature
            String signaturePath = saveBase64Signature(userDTO.getSignature(), existingUser.getId());
            existingUser.setSignaturePath(signaturePath);
        }

        // Handle profile photo update
        if (StringUtils.hasText(userDTO.getProfilePhoto())) {
            // Delete old profile photo if exists
            if (existingUser.getProfilePhotoPath() != null) {
                deleteProfilePhotoFile(existingUser.getProfilePhotoPath());
            }
            // Save new profile photo
            String profilePhotoPath = saveBase64ProfilePhoto(userDTO.getProfilePhoto(), existingUser.getId());
            existingUser.setProfilePhotoPath(profilePhotoPath);
        }

        return userRepository.save(existingUser);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = getUserById(id);
        
        // Delete signature file if exists
        if (user.getSignaturePath() != null) {
            try {
                deleteSignatureFile(user.getSignaturePath());
            } catch (IOException e) {
                System.err.println("Error deleting signature file: " + e.getMessage());
            }
        }
        
        // Delete profile photo file if exists
        if (user.getProfilePhotoPath() != null) {
            try {
                deleteProfilePhotoFile(user.getProfilePhotoPath());
            } catch (IOException e) {
                System.err.println("Error deleting profile photo file: " + e.getMessage());
            }
        }
        
        userRepository.deleteById(id);
    }

    @Transactional
    public User toggleUserActive(Long id) {
        User user = getUserById(id);
        user.setActive(!user.isActive());
        return userRepository.save(user);
    }

    public User authenticate(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Invalid username or password"));
        
        if (!user.getPassword().equals(password)) {
            throw new RuntimeException("Invalid username or password");
        }
        
        if (!user.isActive()) {
            throw new RuntimeException("User account is deactivated");
        }
        
        return user;
    }

    // Signature related methods
    public String saveSignature(Long userId, MultipartFile file) throws IOException {
        User user = getUserById(userId);
        
        // Create signatures directory if it doesn't exist
        Path uploadPath = Paths.get(SIGNATURE_UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String fileExtension = StringUtils.getFilenameExtension(originalFilename);
        String fileName = "signature_" + userId + "_" + UUID.randomUUID().toString() + "." + fileExtension;

        // Delete old signature if exists
        if (user.getSignaturePath() != null) {
            deleteSignatureFile(user.getSignaturePath());
        }

        // Save new signature
        Path targetLocation = uploadPath.resolve(fileName);
        Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

        // Update user with new signature path
        user.setSignaturePath(fileName);
        userRepository.save(user);

        return fileName;
    }

    private String saveBase64Signature(String base64Data, Long userId) throws IOException {
        return saveBase64File(base64Data, userId, SIGNATURE_UPLOAD_DIR, "signature");
    }

    public void deleteSignature(Long userId) throws IOException {
        User user = getUserById(userId);
        if (user.getSignaturePath() != null) {
            deleteSignatureFile(user.getSignaturePath());
            user.setSignaturePath(null);
            userRepository.save(user);
        }
    }

    private void deleteSignatureFile(String fileName) throws IOException {
        Path signaturePath = Paths.get(SIGNATURE_UPLOAD_DIR + fileName);
        if (Files.exists(signaturePath)) {
            Files.delete(signaturePath);
        }
    }

    // Profile photo related methods
    public String saveProfilePhoto(Long userId, MultipartFile file) throws IOException {
        User user = getUserById(userId);
        
        // Create profile photos directory if it doesn't exist
        Path uploadPath = Paths.get(PROFILE_PHOTO_UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String fileExtension = StringUtils.getFilenameExtension(originalFilename);
        String fileName = "profile_" + userId + "_" + UUID.randomUUID().toString() + "." + fileExtension;

        // Delete old profile photo if exists
        if (user.getProfilePhotoPath() != null) {
            deleteProfilePhotoFile(user.getProfilePhotoPath());
        }

        // Save new profile photo
        Path targetLocation = uploadPath.resolve(fileName);
        Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

        // Update user with new profile photo path
        user.setProfilePhotoPath(fileName);
        userRepository.save(user);

        return fileName;
    }

    private String saveBase64ProfilePhoto(String base64Data, Long userId) throws IOException {
        return saveBase64File(base64Data, userId, PROFILE_PHOTO_UPLOAD_DIR, "profile");
    }

    public void deleteProfilePhoto(Long userId) throws IOException {
        User user = getUserById(userId);
        if (user.getProfilePhotoPath() != null) {
            deleteProfilePhotoFile(user.getProfilePhotoPath());
            user.setProfilePhotoPath(null);
            userRepository.save(user);
        }
    }

    private void deleteProfilePhotoFile(String fileName) throws IOException {
        Path profilePhotoPath = Paths.get(PROFILE_PHOTO_UPLOAD_DIR + fileName);
        if (Files.exists(profilePhotoPath)) {
            Files.delete(profilePhotoPath);
        }
    }

    // Common method for saving base64 files
    private String saveBase64File(String base64Data, Long userId, String uploadDir, String filePrefix) throws IOException {
        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Extract base64 data (remove data:image/...;base64, prefix if present)
        String base64Image = base64Data;
        if (base64Data.contains(",")) {
            base64Image = base64Data.split(",")[1];
        }

        // Decode base64
        byte[] imageBytes = Base64.getDecoder().decode(base64Image);

        // Generate unique filename
        String fileName = filePrefix + "_" + (userId != null ? userId : "new") + "_" + UUID.randomUUID().toString() + ".png";

        // Save file
        Path targetLocation = uploadPath.resolve(fileName);
        Files.write(targetLocation, imageBytes);

        return fileName;
    }
    
    public User getUserByFullName(String firstName, String lastName) {
        return userRepository.findByFirstNameIgnoreCaseAndLastNameIgnoreCase(firstName, lastName).orElse(null);
    }

}