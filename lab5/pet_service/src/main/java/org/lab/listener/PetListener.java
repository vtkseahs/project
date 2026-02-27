package org.lab.listener;

import org.lab.Config.RabbitConfig;
import org.lab.dto.PetDto;
import org.lab.models.Pet;
import org.lab.service.Petservice;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PetListener {

    private final Petservice petservice;

    public PetListener(Petservice petservice) {
        this.petservice = petservice;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_GET)
    public PetDto getPet(@Payload Long id) {
        System.out.println("Received GET request for pet id: " + id);
        var pet = petservice.getById(id);
        return pet != null ? petservice.mapToDto(pet) : null;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_CREATE)
    public PetDto createPet(@Payload PetDto dto) {
        System.out.println("Received CREATE request for pet: " + dto.getName());
        var saved = petservice.save(dto);
        return petservice.mapToDto(saved);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_UPDATE)
    public PetDto updatePet(@Payload PetDto dto) {
        System.out.println("Received UPDATE request for pet id: " + dto.getId());
        var updated = petservice.save(dto);
        return petservice.mapToDto(updated);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_DELETE)
    public void deletePet(@Payload Long id) {
        System.out.println("Received DELETE request for pet id: " + id);
        petservice.delete(id);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_LIST)
    public List<PetDto> listPets(@Payload Map<String, Object> filters) {
        if (filters == null) return Collections.emptyList();

        int page = getIntegerParam(filters, "page", 0);
        int size = getIntegerParam(filters, "size", 10);
        String name = getStringParam(filters, "name");
        String breed = getStringParam(filters, "breed");
        String color = getStringParam(filters, "color");
        Integer age = getIntegerParam(filters, "age");

        return petservice.searchPets(name, breed, color, age, page, size);
    }




    @RabbitListener(queues = RabbitConfig.QUEUE_ADD_FRIEND)
    public PetDto addFriend(@Payload Map<String, Long> payload) {
        try {
            System.out.println("Received ADD_FRIEND request: " + payload);
            Long petId = payload.get("petId");
            Long friendId = payload.get("friendId");

            if (petId == null || friendId == null) {
                throw new IllegalArgumentException("Missing petId or friendId in payload");
            }

            petservice.addFriend(petId, friendId);
            var updatedPet = petservice.getById(petId);
            return petservice.mapToDto(updatedPet);
        } catch (Exception e) {
            System.err.println("Error adding friend: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private String getStringParam(Map<String, Object> filters, String key) {
        if (filters == null || !filters.containsKey(key)) return null;
        Object value = filters.get(key);
        return value != null ? value.toString() : null;
    }

    private Integer getIntegerParam(Map<String, Object> filters, String key) {
        if (filters == null || !filters.containsKey(key)) return null;
        Object value = filters.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private int getIntegerParam(Map<String, Object> filters, String key, int defaultValue) {
        Integer value = getIntegerParam(filters, key);
        return value != null ? value : defaultValue;
    }
}
