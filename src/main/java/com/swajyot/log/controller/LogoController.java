package com.swajyot.log.controller;

import com.swajyot.log.service.LogoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/logo")
public class LogoController {

    @Autowired
    private LogoService logoService;

    /**
     * Get the current logo image
     * GET /api/logo
     */
    @GetMapping
    public ResponseEntity<Resource> getLogo() {
        try {
            Resource logoResource = logoService.getLogo();
            
            if (logoResource == null || !logoResource.exists()) {
                return ResponseEntity.notFound().build();
            }

            // Determine content type based on file extension
            String contentType = logoService.getContentType(logoResource.getFilename());
            
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + logoResource.getFilename() + "\"")
                    .body(logoResource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get logo information (metadata)
     * GET /api/logo/info
     */
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getLogoInfo() {
        try {
            Map<String, Object> logoInfo = logoService.getLogoInfo();
            return ResponseEntity.ok(logoInfo);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve logo information"));
        }
    }

    /**
     * Upload/Create a new logo
     * POST /api/logo
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createLogo(@RequestParam("file") MultipartFile file) {
        try {
            // Validate file
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "File is empty"));
            }

            Map<String, Object> result = logoService.saveLogo(file);
            
            if (result.containsKey("error")) {
                return ResponseEntity.badRequest().body(result);
            }
            
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to upload logo: " + e.getMessage()));
        }
    }

    /**
     * Update/Replace existing logo
     * PUT /api/logo
     */
    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> updateLogo(@RequestParam("file") MultipartFile file) {
        try {
            // Validate file
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "File is empty"));
            }

            Map<String, Object> result = logoService.updateLogo(file);
            
            if (result.containsKey("error")) {
                return ResponseEntity.badRequest().body(result);
            }
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to update logo: " + e.getMessage()));
        }
    }

    /**
     * Delete the current logo
     * DELETE /api/logo
     */
    @DeleteMapping
    public ResponseEntity<Map<String, Object>> deleteLogo() {
        try {
            Map<String, Object> result = logoService.deleteLogo();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to delete logo: " + e.getMessage()));
        }
    }
}
