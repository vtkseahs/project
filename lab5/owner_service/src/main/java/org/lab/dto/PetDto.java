package org.lab.dto;


import java.time.LocalDate;
import java.util.List;

public class PetDto {

    private Long id;
    private String name;
    private String breed;
    private LocalDate birthDate;
    private String color;
    private List<Long> friendIds;
    private Long ownerId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBreed() { return breed; }
    public void setBreed(String breed) { this.breed = breed; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public List<Long> getFriendIds() { return friendIds; }
    public void setFriendIds(List<Long> friendIds) { this.friendIds = friendIds; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
}

