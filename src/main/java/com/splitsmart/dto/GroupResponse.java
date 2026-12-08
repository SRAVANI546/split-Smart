package com.splitsmart.dto;

import com.splitsmart.models.Group;
import com.splitsmart.models.User;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record GroupResponse(
        Long id,
        String name,
        String description,
        UserResponse createdBy,
        List<UserResponse> members,
        Instant createdAt
) {

    public static GroupResponse from(Group group) {
        List<UserResponse> members = group.getMembers().stream()
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .map(UserResponse::from)
                .toList();
        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                UserResponse.from(group.getCreatedBy()),
                members,
                group.getCreatedAt()
        );
    }
}
