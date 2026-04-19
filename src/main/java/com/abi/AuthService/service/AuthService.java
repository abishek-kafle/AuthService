package com.abi.AuthService.service;

import com.abi.AuthService.dto.LoginRequest;
import com.abi.AuthService.dto.ProfileRequest;
import com.abi.AuthService.dto.ProfileResponse;
import com.abi.AuthService.dto.RegisterRequest;
import com.abi.AuthService.entity.User;
import com.abi.AuthService.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestTemplate restTemplate;

    @Value("${profile.service.url}")
    private String profileServiceUrl;

    public ProfileResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists: " + request.getEmail());
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .address(request.getAddress())
                .phone(request.getPhone())
                .build();

        User savedUser = userRepository.save(user);

        ProfileRequest profileRequest = new ProfileRequest(
                String.valueOf(savedUser.getId()),
                savedUser.getFirstName() + " " + savedUser.getLastName(),
                savedUser.getAddress()
        );

        return callProfileService(profileRequest);
    }

    public ProfileResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("No user found with email: " + request.getEmail()));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }

        return getProfile(String.valueOf(user.getId()));
    }

    private ProfileResponse callProfileService(ProfileRequest request) {
        ResponseEntity<ProfileResponse> response = restTemplate.postForEntity(
                profileServiceUrl + "/api/profiles",
                request,
                ProfileResponse.class
        );
        return response.getBody();
    }

    public ProfileResponse getProfile(String userId) {
        return restTemplate.getForObject(
                profileServiceUrl + "/api/profiles/" + userId,
                ProfileResponse.class
        );
    }
}
