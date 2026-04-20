package com.abi.AuthService.service;

import com.abi.AuthService.dto.*;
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
    private final JwtService jwtService;

    @Value("${profile.service.url}")
    private String profileServiceUrl;

    public RegisterResponse register(RegisterRequest request) {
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
//                savedUser.getEmail()
        );

//        String token = jwtService.generateToken(user.getEmail());

        ProfileResponse profileResponse = callProfileService(profileRequest);
        return new RegisterResponse(profileResponse.getName(), savedUser.getEmail(), profileResponse.getAddress());
//        return callProfileService(profileRequest);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("No user found with email: " + request.getEmail()));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }

        String token = jwtService.generateToken(user.getEmail());
        ProfileResponse profile = getProfile(String.valueOf(user.getId()));

        return new LoginResponse(token, profile.getUserId(), user.getEmail(), profile.getName(), profile.getAddress());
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
