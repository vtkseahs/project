package org.lab.Service;

import org.lab.dto.OwnerDto;
import org.lab.Models.Owner;
import org.lab.Repositories.OwnerRepo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class OwnerService {

    private final OwnerRepo ownerRepo;

    public OwnerService(OwnerRepo ownerRepo) {
        this.ownerRepo = ownerRepo;
    }

    public List<OwnerDto> getAll() {
        return ownerRepo.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public OwnerDto getById(Long id) {
        return ownerRepo.findById(id)
                .map(this::mapToDto)
                .orElse(null);
    }

    public OwnerDto getByUsername(String username) {
        return ownerRepo.findByUsername(username)
                .map(this::mapToDto)
                .orElse(null);
    }

    public Owner create(OwnerDto dto) {
        return ownerRepo.save(mapToEntity(dto));
    }

    public Owner update(OwnerDto dto) {
        return ownerRepo.save(mapToEntity(dto));
    }

    public void deleteById(Long id) {
        ownerRepo.deleteById(id);
    }


    public OwnerDto mapToDto(Owner owner) {
        if (owner == null) return null;

        OwnerDto dto = new OwnerDto();
        dto.setId(owner.getId());
        dto.setName(owner.getName());
        dto.setBirthDate(owner.getBirthDate());
        dto.setUsername(owner.getUsername());

        return dto;
    }

    public Owner mapToEntity(OwnerDto dto) {
        if (dto == null) return null;

        Owner owner = new Owner();
        owner.setId(dto.getId());
        owner.setName(dto.getName());
        owner.setBirthDate(dto.getBirthDate());
        owner.setUsername(dto.getUsername());

        return owner;
    }
}
