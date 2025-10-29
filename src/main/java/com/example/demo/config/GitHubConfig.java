package com.example.demo.config;



import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
public class GitHubConfig {
    
    @Value("${github.token}")
    private String githubToken;
    
    @Value("${github.repository-owner}")
    private String repositoryOwner;
    
    @Value("${github.repository-name}")
    private String repositoryName;
    
    @Value("${github.branch}")
    private String branch;
}