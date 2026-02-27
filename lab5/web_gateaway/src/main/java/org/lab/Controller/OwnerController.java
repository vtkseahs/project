package org.lab.Controller;

import org.lab.dto.OwnerDto;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/owners")
public class OwnerController {

    private final RabbitTemplate rabbit;
    private static final String OWNER_EXCHANGE = "owner.exchange";

    public OwnerController(RabbitTemplate rabbitTemplate) {
        this.rabbit = rabbitTemplate;
    }

    private Authentication auth() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin(Authentication a) {
        return a.getAuthorities().stream()
                .anyMatch(g -> "ROLE_ADMIN".equals(g.getAuthority()));
    }

    private void checkOwnership(OwnerDto dto) {
        Authentication a = auth();
        if (isAdmin(a)) return;
        if (!Objects.equals(dto.getUsername(), a.getName())) {
            throw new AccessDeniedException("Access denied: not owner");
        }
    }

    @GetMapping("/{id}")
    public OwnerDto getOwnerById(@PathVariable Long id) {
        OwnerDto dto = (OwnerDto) rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.get", id);
        if (dto == null) {
            throw new NoSuchElementException("Owner not found: " + id);
        }
        checkOwnership(dto);
        return dto;
    }

    @GetMapping
    @SuppressWarnings("unchecked")
    public List<OwnerDto> getOwners(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer age,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Authentication a = auth();
        Map<String,Object> params = new HashMap<>();
        params.put("name", name);
        params.put("age", age);
        params.put("page", page);
        params.put("size", size);

        List<OwnerDto> all = (List<OwnerDto>) rabbit.convertSendAndReceive(
                OWNER_EXCHANGE, "owner.list", params);
        if (isAdmin(a)) {
            return all;
        }
        return all.stream()
                .filter(dto -> Objects.equals(dto.getUsername(), a.getName()))
                .collect(Collectors.toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OwnerDto createOwner(@RequestBody OwnerDto dto) {
        Authentication a = auth();
        if (!isAdmin(a) && !Objects.equals(dto.getUsername(), a.getName())) {
            throw new AccessDeniedException("Cannot create owner for another username");
        }
        return (OwnerDto) rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.create", dto);
    }

    @PutMapping("/{id}")
    public OwnerDto updateOwner(@PathVariable Long id, @RequestBody OwnerDto dto) {
        OwnerDto existing = (OwnerDto) rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.get", id);
        if (existing == null) {
            throw new NoSuchElementException("Owner not found: " + id);
        }
        checkOwnership(existing);
        dto.setId(id);
        if (!isAdmin(auth()) && !Objects.equals(existing.getUsername(), dto.getUsername())) {
            throw new AccessDeniedException("Cannot change username");
        }
        return (OwnerDto) rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.update", dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOwner(@PathVariable Long id) {
        OwnerDto existing = (OwnerDto) rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.get", id);
        if (existing == null) {
            throw new NoSuchElementException("Owner not found: " + id);
        }
        checkOwnership(existing);
        rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.delete", id);
    }
}

