package com.example.demo.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.service.GitHubImageService;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
@Tag(name = "GitHub Image Management", description = "APIs for uploading and fetching images from GitHub repository")
public class ImageController {

    @Autowired
    private GitHubImageService gitHubImageService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload image", description = "Upload an image to GitHub repository with the specified ID as filename")
    public ResponseEntity<?> uploadImage(
            @Parameter(description = "ID to be used as image name") 
            @RequestParam("id") String id,
            
            @Parameter(description = "Image file to upload (JPEG, PNG, GIF)") 
            @RequestParam("file") MultipartFile file) {
        
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "File cannot be empty"));
            }
            
            String imageUrl = gitHubImageService.uploadImage(id, file);
            return ResponseEntity.ok(Map.of(
                    "message", "Image uploaded successfully",
                    "id", id,
                    "imageUrl", imageUrl,
                    "htmlEmbed", "<img src=\"" + imageUrl + "\" alt=\"" + id + "\" />"
            ));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to upload image: " + e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get image", description = "Fetch image from GitHub repository by ID")
    public ResponseEntity<?> getImage(
            @Parameter(description = "ID of the image to fetch") 
            @PathVariable String id) {
        
        try {
            Map<String, Object> imageData = gitHubImageService.getImage(id);
            return ResponseEntity.ok(imageData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Image not found for ID: " + id));
        }
    }



    @DeleteMapping("/{id}")
    @Operation(summary = "Delete image", description = "Delete image from GitHub repository by ID")
    public ResponseEntity<?> deleteImage(
            @Parameter(description = "ID of the image to delete") 
            @PathVariable String id) {
        
        try {
            boolean deleted = gitHubImageService.deleteImage(id);
            if (deleted) {
                return ResponseEntity.ok(Map.of("message", "Image deleted successfully", "id", id));
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Image not found for ID: " + id));
            }
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to delete image: " + e.getMessage()));
        }
    }
}