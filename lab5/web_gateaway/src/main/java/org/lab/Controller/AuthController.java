package org.lab.Controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.lab.dto.LoginRequest;
import org.lab.dto.OwnerDto;
import org.lab.dto.RegisterRequest;
import org.lab.models.Role;
import org.lab.models.User;
import org.lab.security.UserDetailsServiceImpl;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final UserDetailsServiceImpl userDetailsService;
    private final RabbitTemplate rabbitTemplate;

    public AuthController(AuthenticationManager authManager,
                          UserDetailsServiceImpl userDetailsService,
                          RabbitTemplate rabbitTemplate) {
        this.authManager = authManager;
        this.userDetailsService = userDetailsService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public void register(@RequestBody RegisterRequest req) {
        Set<Role> roles = (req.getRoles() == null || req.getRoles().isEmpty())
                ? Collections.singleton(Role.ROLE_USER)
                : req.getRoles().stream()
                .map(String::toUpperCase)
                .map(Role::valueOf)
                .collect(Collectors.toSet());

        User user = userDetailsService.registerUser(req.getUsername(), req.getPassword(), roles);

        OwnerDto dto = new OwnerDto();
        dto.setName(req.getName());
        dto.setBirthDate(req.getBirthDate());
        dto.setUsername(req.getUsername());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                rabbitTemplate.convertAndSend("owner.exchange", "owner.create", dto);
            }
        });
    }

    @PostMapping("/login")
    public void login(@RequestBody LoginRequest req) {
        Authentication token = new UsernamePasswordAuthenticationToken(
                req.getUsername(), req.getPassword()
        );
        authManager.authenticate(token);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request, HttpServletResponse response) throws ServletException {
        request.logout();
    }
}
