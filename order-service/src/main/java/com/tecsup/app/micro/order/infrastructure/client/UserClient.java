package com.tecsup.app.micro.order.infrastructure.client;

import com.tecsup.app.micro.order.domain.exception.UserNotFoundException;
import com.tecsup.app.micro.order.domain.exception.UserServiceException;
import com.tecsup.app.micro.order.infrastructure.client.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserClient {

    private final RestTemplate restTemplate;

    @Value("${user.service.url}")
    private String userServiceUrl;

    public UserDTO getUserById(Long userId) {
        log.info("Calling User Service to validate user with id: {}", userId);

        String url = this.userServiceUrl + "/api/users/" + userId;

        try {
            UserDTO user = restTemplate.getForObject(url, UserDTO.class);
            log.info("User retrieved successfully: {}", user);
            return user;
        } catch (HttpClientErrorException.NotFound e) {
            log.error("User not found with id: {}", userId);
            throw new UserNotFoundException(userId);
        } catch (Exception e) {
            log.error("Error calling User Service: {}", e.getMessage());
            throw new UserServiceException("Error calling User Service: " + e.getMessage(), e);
        }
    }
}
