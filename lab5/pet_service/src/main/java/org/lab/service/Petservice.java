package org.lab.service;

import org.lab.dto.PetDto;
import org.lab.models.Pet;
import org.lab.models.Color;
import org.lab.Repository.PetRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class Petservice {

    private final PetRepo petRepository;

    public Petservice(PetRepo petRepository) {
        this.petRepository = petRepository;
    }

    @Transactional
    public Pet save(PetDto dto) {
        Pet pet = new Pet();
        pet.setName(dto.getName());
        pet.setBreed(dto.getBreed());
        pet.setBirthDate(dto.getBirthDate());

        try {
            pet.setColor(Color.valueOf(dto.getColor().toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid color value: " + dto.getColor());
        }

        pet.setOwnerId(dto.getOwnerId());

        if (dto.getFriendIds() != null && !dto.getFriendIds().isEmpty()) {
            List<Pet> friends = petRepository.findAllById(dto.getFriendIds());
            pet.setFriends(new ArrayList<>(friends));
        } else {
            pet.setFriends(new ArrayList<>());
        }

        Pet savedPet = petRepository.save(pet);

        if (savedPet.getFriends() != null && !savedPet.getFriends().isEmpty()) {
            for (Pet friend : savedPet.getFriends()) {
                if (friend.getFriends() == null) {
                    friend.setFriends(new ArrayList<>());
                }
                if (!friend.getFriends().contains(savedPet)) {
                    friend.getFriends().add(savedPet);
                    petRepository.save(friend);
                }
            }
        }

        return savedPet;
    }

    public Pet getById(Long id) {
        return petRepository.findById(id).orElse(null);
    }

    public List<Pet> getAll() {
        return petRepository.findAll();
    }

    public List<Pet> getByOwnerId(Long ownerId) {
        return petRepository.findByOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public List<PetDto> searchPets(String name, String breed, String color, Integer age, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        List<Pet> pets;

        boolean allFiltersEmpty = (name == null || name.isBlank()) &&
                (breed == null || breed.isBlank()) &&
                (color == null || color.isBlank()) &&
                age == null;

        if (allFiltersEmpty) {
            pets = petRepository.findAll(pageable).getContent();
        } else {
            pets = petRepository.findWithFriendsByFilters(
                    name != null ? name : "",
                    breed != null ? breed : "",
                    color != null ? color : "",
                    age != null ? age : -1,
                    pageable
            );
        }

        return pets.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long id) {
        Pet pet = petRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pet not found"));

        List<Pet> allPets = petRepository.findAll();
        for (Pet p : allPets) {
            if (p.getFriends() != null && p.getFriends().remove(pet)) {
                petRepository.save(p);
            }
        }

        petRepository.delete(pet);
    }

    @Transactional
    public void addFriend(Long petId, Long friendId) {
        if (petId.equals(friendId)) {
            throw new IllegalArgumentException("Pet cannot be a friend to itself.");
        }

        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new IllegalArgumentException("Pet not found"));
        Pet friend = petRepository.findById(friendId)
                .orElseThrow(() -> new IllegalArgumentException("Friend not found"));

        if (pet.getFriends() == null) pet.setFriends(new ArrayList<>());
        if (friend.getFriends() == null) friend.setFriends(new ArrayList<>());

        if (!pet.getFriends().contains(friend)) {
            pet.getFriends().add(friend);
            friend.getFriends().add(pet);
            petRepository.save(pet);
            petRepository.save(friend);
        }
    }

    public List<Pet> getFriends(Long petId) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new IllegalArgumentException("Pet not found"));
        return pet.getFriends();
    }

    @Transactional
    public void updateOwner(Long petId, Long newOwnerId) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new IllegalArgumentException("Pet not found"));
        pet.setOwnerId(newOwnerId);
        petRepository.save(pet);
    }

    public PetDto mapToDto(Pet pet) {
        PetDto dto = new PetDto();
        dto.setId(pet.getId());
        dto.setName(pet.getName());
        dto.setBreed(pet.getBreed());
        dto.setBirthDate(pet.getBirthDate());
        dto.setColor(pet.getColor().name());
        dto.setOwnerId(pet.getOwnerId());

        if (pet.getFriends() != null && !pet.getFriends().isEmpty()) {
            List<Long> friendIds = pet.getFriends().stream()
                    .map(Pet::getId)
                    .collect(Collectors.toList());
            dto.setFriendIds(friendIds);
        }

        return dto;
    }
}
