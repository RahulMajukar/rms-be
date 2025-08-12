package com.swajyot.log.service;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LogoService {

    private static final String LOGO_PATH = "C:\\Users\\newuser\\Desktop\\properlogmgmt\\be\\swajyot-logmgmt-be\\src\\main\\resources\\static\\images\\agilogo.png";
    private static final String IMAGES_DIR = "C:\\Users\\newuser\\Desktop\\properlogmgmt\\be\\swajyot-logmgmt-be\\src\\main\\resources\\static\\images";
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList("png", "jpg", "jpeg", "gif", "bmp", "svg");
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB

    /**
     * Get the current logo as a Resource	    
     */
    public Resource getLogo() {
        File logoFile = new File(LOGO_PATH);
        if (logoFile.exists() && logoFile.isFile()) {
            return new FileSystemResource(logoFile);
        }
        return null;
    }

    /**
     * Get logo information and metadata
     */
    public Map<String, Object> getLogoInfo() {
        Map<String, Object> info = new HashMap<>();
        File logoFile = new File(LOGO_PATH);
        
        if (logoFile.exists() && logoFile.isFile()) {
            info.put("exists", true);
            info.put("name", logoFile.getName());
            info.put("size", logoFile.length());
            info.put("sizeFormatted", formatFileSize(logoFile.length()));
            info.put("lastModified", LocalDateTime.ofEpochSecond(
                logoFile.lastModified() / 1000, 0, 
                java.time.ZoneOffset.systemDefault().getRules().getOffset(java.time.Instant.now())
            ).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            info.put("path", LOGO_PATH);
            info.put("extension", getFileExtension(logoFile.getName()));
            info.put("contentType", getContentType(logoFile.getName()));
        } else {
            info.put("exists", false);
            info.put("message", "No logo found");
        }
        
        return info;
    }

    /**
     * Save/Create a new logo
     */
    public Map<String, Object> saveLogo(MultipartFile file) throws IOException {
        return processLogoUpload(file, false);
    }

    /**
     * Update/Replace existing logo
     */
    public Map<String, Object> updateLogo(MultipartFile file) throws IOException {
        return processLogoUpload(file, true);
    }

    /**
     * Delete the current logo
     */
    public Map<String, Object> deleteLogo() {
        Map<String, Object> result = new HashMap<>();
        File logoFile = new File(LOGO_PATH);
        
        if (logoFile.exists() && logoFile.isFile()) {
            if (logoFile.delete()) {
                result.put("success", true);
                result.put("message", "Logo deleted successfully");
            } else {
                result.put("error", "Failed to delete logo file");
            }
        } else {
            result.put("error", "No logo found to delete");
        }
        
        return result;
    }

    /**
     * Process logo upload (common logic for create and update)
     */
    private Map<String, Object> processLogoUpload(MultipartFile file, boolean isUpdate) throws IOException {
        Map<String, Object> result = new HashMap<>();
        
        // Validate file size
        if (file.getSize() > MAX_FILE_SIZE) {
            result.put("error", "File size exceeds maximum allowed size of " + formatFileSize(MAX_FILE_SIZE));
            return result;
        }

        // Validate file type
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !isValidImageFile(originalFilename)) {
            result.put("error", "Invalid file type. Allowed types: " + String.join(", ", ALLOWED_EXTENSIONS));
            return result;
        }

        // Create images directory if it doesn't exist
        File imagesDir = new File(IMAGES_DIR);
        if (!imagesDir.exists()) {
            imagesDir.mkdirs();
        }

        // Check if logo already exists (for create operation)
        File logoFile = new File(LOGO_PATH);
        if (!isUpdate && logoFile.exists()) {
            result.put("error", "Logo already exists. Use PUT method to update.");
            return result;
        }

        // Create backup of existing file if updating
        File backupFile = null;
        if (isUpdate && logoFile.exists()) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            backupFile = new File(IMAGES_DIR + "\\agilogo_backup_" + timestamp + ".png");
            Files.copy(logoFile.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        try {
            // Save the new logo
            Path logoPath = Paths.get(LOGO_PATH);
            Files.copy(file.getInputStream(), logoPath, StandardCopyOption.REPLACE_EXISTING);

            // Prepare success response
            result.put("success", true);
            result.put("message", isUpdate ? "Logo updated successfully" : "Logo created successfully");
            result.put("filename", "agilogo.png");
            result.put("originalFilename", originalFilename);
            result.put("size", file.getSize());
            result.put("sizeFormatted", formatFileSize(file.getSize()));
            result.put("contentType", file.getContentType());
            result.put("uploadTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            
            if (backupFile != null) {
                result.put("backupCreated", backupFile.getName());
            }

        } catch (IOException e) {
            // Restore backup if update failed
            if (backupFile != null && backupFile.exists()) {
                try {
                    Files.copy(backupFile.toPath(), Paths.get(LOGO_PATH), StandardCopyOption.REPLACE_EXISTING);
                    backupFile.delete();
                } catch (IOException restoreException) {
                    // Log restore failure
                }
            }
            throw e;
        }

        return result;
    }

    /**
     * Validate if the file is a valid image
     */
    private boolean isValidImageFile(String filename) {
        String extension = getFileExtension(filename);
        return ALLOWED_EXTENSIONS.contains(extension);
    }

    /**
     * Get file extension
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf('.') == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    /**
     * Get content type based on file extension
     */
    public String getContentType(String filename) {
        if (filename == null) return "application/octet-stream";
        
        String extension = getFileExtension(filename);
        switch (extension) {
            case "png": return "image/png";
            case "jpg":
            case "jpeg": return "image/jpeg";
            case "gif": return "image/gif";
            case "bmp": return "image/bmp";
            case "svg": return "image/svg+xml";
            default: return "application/octet-stream";
        }
    }

    /**
     * Format file size in human readable format
     */
    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}