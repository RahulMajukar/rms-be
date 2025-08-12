// User.java
package com.swajyot.log.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String username;
    
    @Column(nullable = false)
    private String password;
    
    // Name prefix (Mr., Mrs., Miss, etc.)
    @Column
    private String namePrefix;
    
    // Updated to match frontend fields
    @Column(nullable = false)
    private String firstName;
    
    @Column(nullable = false)
    private String lastName;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column
    private String phone;
    
    @Column
    private LocalDate dateOfBirth;
    
    // Gender field
    @Enumerated(EnumType.STRING)
    @Column
    private Gender gender;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
    
    private boolean active = true;
    
    // Signature file path
    @Column
    private String signaturePath;
    
    // Profile photo file path
    @Column
    private String profilePhotoPath;
    
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        // Generate username if not provided
        if (this.username == null || this.username.isEmpty()) {
            this.username = generateUsername();
        }
    }
    
    private String generateUsername() {
        // Generate username from first and last name
        String baseUsername = (firstName + "." + lastName).toLowerCase()
            .replaceAll("[^a-zA-Z0-9.]", "");
        return baseUsername;
    }
    
    // Computed property for full name
    public String getName() {
        String fullName = "";
        if (namePrefix != null && !namePrefix.isEmpty()) {
            fullName += namePrefix + " ";
        }
        fullName += firstName + " " + lastName;
        return fullName;
    }
    
    // Calculate age from date of birth
    public Integer getAge() {
        if (dateOfBirth != null) {
            return LocalDate.now().getYear() - dateOfBirth.getYear();
        }
        return null;
    }
    
//    public enum Role { 
//        SHIFT_INCHARGE, QUALITY_ENGINEER, QUALITY_HOD ,MASTER, MANAGER, ADMIN,USER
//    	
//    }
    public enum Role {  
        SHIFT_ENGINEER,
        QUALITY_MANAGER,
        QUALITY_HOD,
        MASTER,
        MANAGER,
        ADMIN,
        USER
    }
    
    public enum Gender {
        MALE, FEMALE, OTHER
    }
}