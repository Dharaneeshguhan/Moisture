package com.example.backend.service;

import com.example.backend.dto.UserProfileDTO;
import com.example.backend.model.User;
import com.example.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    private final String UPLOAD_DIR = "./uploads/profile-pictures/";

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        return userRepository.findUserWithProfile(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
    }

    public UserProfileDTO getUserProfile() {
        try {
            User user = getCurrentUser();
            if (user == null) {
                throw new UsernameNotFoundException("User not found");
            }
            return convertToDTO(user);
        } catch (Exception e) {
            throw new RuntimeException("Error fetching user profile: " + e.getMessage(), e);
        }
    }

    @Transactional
    public UserProfileDTO updateUserProfile(UserProfileDTO userProfileDTO) {
        User user = getCurrentUser();
        
        // Update user fields
        user.setName(userProfileDTO.getName());
        user.setFullName(userProfileDTO.getFullName());
        user.setPhone(userProfileDTO.getPhone());
        user.setDepartment(userProfileDTO.getDepartment());
        user.setPosition(userProfileDTO.getPosition());
        
        User updatedUser = userRepository.save(user);
        return convertToDTO(updatedUser);
    }

    @Transactional
    public String updateProfilePicture(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String fileExtension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String newFilename = UUID.randomUUID().toString() + fileExtension;
        Path filePath = uploadPath.resolve(newFilename);

        // Save the file
        Files.copy(file.getInputStream(), filePath);

        // Update user's profile picture path
        User user = getCurrentUser();
        
        // Delete old profile picture if exists
        if (user.getProfilePicture() != null && !user.getProfilePicture().isEmpty()) {
            try {
                Path oldFilePath = Paths.get(user.getProfilePicture());
                Files.deleteIfExists(oldFilePath);
            } catch (IOException e) {
                // Log the error but continue with updating the new picture
                System.err.println("Failed to delete old profile picture: " + e.getMessage());
            }
        }
        
        user.setProfilePicture(filePath.toString());
        userRepository.save(user);

        return "/api/users/profile/picture/" + newFilename; // Return the URL path
    }

    public String getUploadDir() {
        return UPLOAD_DIR;
    }

    private UserProfileDTO convertToDTO(User user) {
        UserProfileDTO dto = new UserProfileDTO();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setDepartment(user.getDepartment());
        dto.setPosition(user.getPosition());
        dto.setRole(user.getRole());
        dto.setLastLogin(user.getLastLogin() != null ? user.getLastLogin().toString() : null);
        dto.setProfilePicture(user.getProfilePicture());
        return dto;
    }
}
