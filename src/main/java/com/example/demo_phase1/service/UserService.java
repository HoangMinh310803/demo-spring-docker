package com.example.demo_phase1.service;

import com.example.demo_phase1.dto.PostDTO;
import com.example.demo_phase1.dto.UserDTO;
import com.example.demo_phase1.entity.User;
import com.example.demo_phase1.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public Optional<UserDTO> getUserById(Long id) {
        return userRepository.findById(id).map(this::mapToDTO);
    }

    public UserDTO createUser(UserDTO userDTO) {
        User user = mapToEntity(userDTO);
        User savedUser = userRepository.save(user);
        return mapToDTO(savedUser);
    }

    public UserDTO updateUser(Long id, UserDTO userDetails) {
        return userRepository.findById(id).map(user -> {
            user.setUsername(userDetails.getUsername());
            user.setEmail(userDetails.getEmail());
            // Update posts or other fields if required
            return mapToDTO(userRepository.save(user));
        }).orElseThrow(() -> new RuntimeException("User not found"));
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    private UserDTO mapToDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());

        if (user.getPosts() != null) {
            List<PostDTO> postDTOs = user.getPosts().stream().map(post -> {
                PostDTO postDTO = new PostDTO();
                postDTO.setId(post.getId());
                postDTO.setTitle(post.getTitle());
                postDTO.setContent(post.getContent());
                return postDTO;
            }).collect(Collectors.toList());
            dto.setPosts(postDTOs);
        }

        return dto;
    }

    private User mapToEntity(UserDTO dto) {
        User user = new User();
        user.setId(dto.getId());
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        // Handle mapping posts backwards if required for your logic
        return user;
    }
}
