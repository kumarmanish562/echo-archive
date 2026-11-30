package com.echoarchive.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * System Controller
 * 
 * Provides system-level endpoints for health checks and application information.
 */
@RestController
@RequestMapping("/api/v1/system")
public class SystemController {

    @Value("${application.version:0.1.0}")
    private String applicationVersion;

    @Value("${application.name:EchoArchive API}")
    private String applicationName;

    /**
     * Get application status and information.
     * 
     * @return Application status information
     */
    @GetMapping("/status")
    public ResponseEntity<SystemStatus> getStatus() {
        SystemStatus status = new SystemStatus();
        status.setApplication(applicationName);
        status.setVersion(applicationVersion);
        status.setStatus("UP");
        status.setMessage("Application is running");
        
        return ResponseEntity.ok(status);
    }

    /**
     * System status DTO
     */
    public static class SystemStatus {
        private String application;
        private String version;
        private String status;
        private String message;

        public String getApplication() { return application; }
        public void setApplication(String application) { this.application = application; }
        
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}