package org.lab.Controller;

import org.lab.dto.PetDto;
import org.lab.dto.OwnerDto;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/pets")
public class PetController {

    private final RabbitTemplate rabbit;
    private static final String PET_EXCHANGE = "pet.exchange";
    private static final String OWNER_EXCHANGE = "owner.exchange";

    public PetController(RabbitTemplate rabbitTemplate) {
        this.rabbit = rabbitTemplate;
    }

    private Authentication auth() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin(Authentication a) {
        return a.getAuthorities().stream()
                .anyMatch(g -> "ROLE_ADMIN".equals(g.getAuthority()));
    }

    private OwnerDto fetchOwner(Long ownerId) {
        return (OwnerDto) rabbit.convertSendAndReceive(OWNER_EXCHANGE, "owner.get", ownerId);
    }

    private void checkOwnership(PetDto dto) {
        Authentication a = auth();
        if (isAdmin(a)) return;
        OwnerDto owner = fetchOwner(dto.getOwnerId());

        System.out.println("Owner username: " + (owner != null ? owner.getUsername() : "null"));
        System.out.println("Authenticated username: " + a.getName());

        if (owner == null || !owner.getUsername().equals(a.getName())) {
            throw new AccessDeniedException("Access denied: not owner");
        }
    }

    @GetMapping("/{id}")
    public PetDto getPetById(@PathVariable Long id) {
        Authentication a = auth();
        PetDto dto = (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.get", id);
        if (dto == null) {
            throw new NoSuchElementException("Pet not found: " + id);
        }
        checkOwnership(dto);
        return dto;
    }

    @GetMapping
    public List<PetDto> getPets(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String breed,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) Integer age,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Authentication a = auth();
        Map<String, Object> params = new HashMap<>();
        if (name != null) params.put("name", name);
        if (breed != null) params.put("breed", breed);
        if (color != null) params.put("color", color);
        if (age != null) params.put("age", age);
        params.put("page", page);
        params.put("size", size);

        params.put("__TypeId__", "java.util.Map");

        Object response = rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.list", params);

        List<PetDto> all = response != null ? (List<PetDto>) response : Collections.emptyList();

        if (isAdmin(a)) {
            return all;
        }

        return all.stream()
                .filter(dto -> {
                    OwnerDto owner = fetchOwner(dto.getOwnerId());
                    return owner != null && owner.getUsername().equals(a.getName());
                })
                .collect(Collectors.toList());
    }



    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PetDto createPet(@RequestBody PetDto dto) {
        Authentication a = auth();
        if (!isAdmin(a)) {
            OwnerDto owner = fetchOwner(dto.getOwnerId());

            System.out.println("Owner username: " + (owner != null ? owner.getUsername() : "null"));
            System.out.println("Authenticated username: " + a.getName());

            if (owner == null) {
                System.out.println("Owner not found");
            }

            if (owner == null || !owner.getUsername().equals(a.getName())) {
                throw new AccessDeniedException("Cannot create pet for another owner");
            }
        }
        return (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.create", dto);
    }

    @PutMapping("/{id}")
    public PetDto updatePet(@PathVariable Long id, @RequestBody PetDto dto) {
        Authentication a = auth();
        PetDto existing = (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.get", id);
        if (existing == null) {
            throw new NoSuchElementException("Pet not found: " + id);
        }
        checkOwnership(existing);
        dto.setId(id);
        if (!isAdmin(a) && !Objects.equals(existing.getOwnerId(), dto.getOwnerId())) {
            throw new AccessDeniedException("Cannot change owner");
        }
        return (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.update", dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePet(@PathVariable Long id) {
        PetDto existing = (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.get", id);
        if (existing == null) {
            throw new NoSuchElementException("Pet not found: " + id);
        }
        checkOwnership(existing);
        rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.delete", id);
    }

    @PostMapping("/{id}/friends/{friendId}")
    public PetDto addFriend(
            @PathVariable("id") Long petId,
            @PathVariable("friendId") Long friendId
    ) {
        PetDto existing = (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.get", petId);
        if (existing == null) {
            throw new NoSuchElementException("Pet not found: " + petId);
        }
        checkOwnership(existing);

        Map<String, Long> payload = Map.of("petId", petId, "friendId", friendId);

        return (PetDto) rabbit.convertSendAndReceive(PET_EXCHANGE, "pet.addFriend", payload);
    }


    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleNotFound(NoSuchElementException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> handleAccessDenied(AccessDeniedException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleOtherExceptions(Exception ex) {
        ex.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Internal server error"));
    }
}
