package com.example.arsu.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "ffmpeg")
public class FfmpegProperties {
    private String path = "ffmpeg";

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }
}
