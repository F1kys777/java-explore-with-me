package ru.practicum.event.mapper;

import org.springframework.stereotype.Component;
import ru.practicum.event.model.Location;
import ru.practicum.event.dto.LocationDto;

@Component
public class LocationMapper {

    public Location toLocation(LocationDto dto) {
        if (dto == null) {
            return null;
        }
        Location location = new Location();
        location.setLat(dto.getLat());
        location.setLon(dto.getLon());
        return location;
    }

    public LocationDto toDto(Location location) {
        if (location == null) {
            return null;
        }
        LocationDto dto = new LocationDto();
        dto.setLat(location.getLat());
        dto.setLon(location.getLon());
        return dto;
    }
}