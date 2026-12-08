package com.splitsmart.services;

import com.splitsmart.dto.GroupRequest;
import com.splitsmart.dto.GroupResponse;
import com.splitsmart.exceptions.ApiException;
import com.splitsmart.models.Group;
import com.splitsmart.models.User;
import com.splitsmart.repositories.ExpenseRepository;
import com.splitsmart.repositories.GroupRepository;
import com.splitsmart.repositories.SettlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final ExpenseRepository expenseRepository;
    private final SettlementRepository settlementRepository;
    private final UserService userService;

    public GroupService(GroupRepository groupRepository,
                        ExpenseRepository expenseRepository,
                        SettlementRepository settlementRepository,
                        UserService userService) {
        this.groupRepository = groupRepository;
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.userService = userService;
    }

    @Transactional
    public GroupResponse create(GroupRequest request) {
        User creator = userService.getCurrentUser();
        Group group = new Group();
        group.setName(request.name().trim());
        group.setDescription(request.description());
        group.setCreatedBy(creator);
        group.getMembers().add(creator);
        return GroupResponse.from(groupRepository.save(group));
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> listForCurrentUser() {
        User current = userService.getCurrentUser();
        return groupRepository.findByMembersId(current.getId()).stream()
                .map(GroupResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupResponse get(Long groupId) {
        return GroupResponse.from(getMemberGroup(groupId));
    }

    @Transactional(readOnly = true)
    public Group getMemberGroup(Long groupId) {
        Group group = findGroup(groupId);
        if (!isMember(group, userService.getCurrentUser())) {
            throw ApiException.forbidden("You are not a member of this group");
        }
        return group;
    }

    @Transactional(readOnly = true)
    public Group findGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> ApiException.notFound("Group not found with id " + groupId));
    }

    @Transactional
    public GroupResponse update(Long groupId, GroupRequest request) {
        Group group = getMemberGroup(groupId);
        group.setName(request.name().trim());
        group.setDescription(request.description());
        return GroupResponse.from(groupRepository.save(group));
    }

    @Transactional
    public void delete(Long groupId) {
        Group group = getMemberGroup(groupId);
        settlementRepository.deleteByGroupId(groupId);
        expenseRepository.deleteAll(expenseRepository.findByGroupId(groupId));
        groupRepository.delete(group);
    }

    @Transactional
    public GroupResponse addMember(Long groupId, String email) {
        Group group = getMemberGroup(groupId);
        User member = userService.getByEmail(email.trim());
        if (isMember(group, member)) {
            throw ApiException.conflict(member.getEmail() + " is already a member of this group");
        }
        group.getMembers().add(member);
        return GroupResponse.from(groupRepository.save(group));
    }

    @Transactional
    public GroupResponse removeMember(Long groupId, Long userId) {
        Group group = getMemberGroup(groupId);
        User member = userService.getById(userId);
        if (group.getCreatedBy().getId().equals(member.getId())) {
            throw ApiException.badRequest("The group owner cannot be removed from the group");
        }
        if (!isMember(group, member)) {
            throw ApiException.notFound("User " + userId + " is not a member of this group");
        }
        group.getMembers().remove(member);
        return GroupResponse.from(groupRepository.save(group));
    }

    public boolean isMember(Group group, User user) {
        return group.getMembers().stream()
                .anyMatch(member -> member.getId().equals(user.getId()));
    }
}
