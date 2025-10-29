package com.example.demo.service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.kohsuke.github.GHContent;
import org.kohsuke.github.GHRepository;
import org.kohsuke.github.GitHub;
import org.kohsuke.github.GitHubBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.config.GitHubConfig;

@Service
public class GitHubImageService {

    @Autowired
    private GitHubConfig gitHubConfig;

    private GitHub connectToGitHub() throws IOException {
        return new GitHubBuilder()
                .withOAuthToken(gitHubConfig.getGithubToken())
                .build();
    }


public String uploadImage(String id, MultipartFile file) throws IOException {
    String repo = gitHubConfig.getRepositoryOwner() + "/" + gitHubConfig.getRepositoryName();
    String branch = gitHubConfig.getBranch();
    String path = "images/" + id + getFileExtension(file.getOriginalFilename());
    String url = String.format("https://api.github.com/repos/%s/contents/%s", repo, path);

    // Base64 encode binary content (as GitHub API expects)
    String contentBase64 = Base64.getEncoder().encodeToString(file.getBytes());

    Map<String, Object> body = new HashMap<>();
    body.put("message", "Upload image: " + path);
    body.put("content", contentBase64);
    body.put("branch", branch);

    HttpHeaders headers = new HttpHeaders();
    headers.set("Authorization", "Bearer " + gitHubConfig.getGithubToken());
    headers.set("Accept", "application/vnd.github.v3+json");
    headers.setContentType(MediaType.APPLICATION_JSON);

    HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.PUT, entity, Map.class);

    if (response.getStatusCode().is2xxSuccessful()) {
        return String.format("https://raw.githubusercontent.com/%s/%s/%s/%s",
                gitHubConfig.getRepositoryOwner(),
                gitHubConfig.getRepositoryName(),
                branch,
                path);
    } else {
        throw new IOException("GitHub upload failed: " + response.getStatusCode());
    }
}
    private void createFile(GHRepository repository, String path, String content, String message) throws IOException {
        try {
            repository.createContent()
                    .path(path)
                    .content(content)
                    .message(message)
                    .branch(gitHubConfig.getBranch())
                    .commit();
        } catch (IOException e) {
            System.out.println("First attempt failed: " + e.getMessage());
            try {
                repository.createContent()
                        .path("images/.gitkeep")
                        .content("")
                        .message("Create images directory")
                        .branch(gitHubConfig.getBranch())
                        .commit();
                System.out.println("Created images directory");
            } catch (IOException ignored) {
                System.out.println("Images directory may already exist");
            }

            // Retry
            repository.createContent()
                    .path(path)
                    .content(content)
                    .message(message)
                    .branch(gitHubConfig.getBranch())
                    .commit();
            System.out.println("File created successfully on retry");
        }
    }

    public Map<String, Object> getImage(String id) throws IOException {
        GitHub github = connectToGitHub();
        GHRepository repository = github.getRepository(
                gitHubConfig.getRepositoryOwner() + "/" + gitHubConfig.getRepositoryName());

        String[] extensions = {".jpg", ".jpeg", ".png", ".gif"};

        for (String ext : extensions) {
            String path = "images/" + id + ext;
            try {
                GHContent content = repository.getFileContent(path, gitHubConfig.getBranch());
                Map<String, Object> result = new HashMap<>();
                result.put("id", id);
                result.put("imageUrl", getRawImageUrl(repository, path));
                result.put("contentType", getContentType(ext));
                result.put("size", content.getSize());
                result.put("sha", content.getSha());
                result.put("path", path);
                return result;
            } catch (IOException ignored) {}
        }

        throw new IOException("Image not found for ID: " + id);
    }

    public boolean deleteImage(String id) throws IOException {
        GitHub github = connectToGitHub();
        GHRepository repository = github.getRepository(
                gitHubConfig.getRepositoryOwner() + "/" + gitHubConfig.getRepositoryName());

        String[] extensions = {".jpg", ".jpeg", ".png", ".gif"};

        for (String ext : extensions) {
            String path = "images/" + id + ext;
            try {
                GHContent content = repository.getFileContent(path, gitHubConfig.getBranch());
                content.delete("Delete image: " + id);
                return true;
            } catch (IOException ignored) {}
        }
        return false;
    }

    private boolean isUrlAccessible(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            int response = connection.getResponseCode();
            System.out.println("URL check: " + urlString + " -> " + response);
            return response == HttpURLConnection.HTTP_OK;
        } catch (Exception e) {
            System.out.println("URL check failed: " + e.getMessage());
            return false;
        }
    }

    private String getRawImageUrl(GHRepository repository, String path) {
        return String.format("https://raw.githubusercontent.com/%s/%s/%s/%s",
                gitHubConfig.getRepositoryOwner(),
                gitHubConfig.getRepositoryName(),
                gitHubConfig.getBranch(),
                path);
    }

    private boolean isImageFile(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null &&
                (contentType.startsWith("image/jpeg") ||
                 contentType.startsWith("image/png") ||
                 contentType.startsWith("image/gif"));
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return ".jpg";
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String getContentType(String ext) {
        switch (ext.toLowerCase()) {
            case ".jpg":
            case ".jpeg": return "image/jpeg";
            case ".png": return "image/png";
            case ".gif": return "image/gif";
            default: return "application/octet-stream";
        }
    }
}
