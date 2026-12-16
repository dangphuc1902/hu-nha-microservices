package com.fpm2025.user_auth_service.service.imp;

import com.fpm2025.user_auth_service.entity.FamilyEntity;
import com.fpm2025.user_auth_service.entity.FamilyInvitationEntity;
import com.fpm2025.user_auth_service.entity.FamilyMemberEntity;
import com.fpm2025.user_auth_service.entity.FamilyRole;
import com.fpm2025.user_auth_service.entity.UserEntity;
import com.fpm2025.user_auth_service.payload.request.CreateFamilyRequest;
import com.fpm2025.user_auth_service.payload.request.InviteMemberRequest;
import com.fpm2025.user_auth_service.payload.response.FamilyInvitationResponse;
import com.fpm2025.user_auth_service.payload.response.FamilyMemberResponse;
import com.fpm2025.user_auth_service.payload.response.FamilyResponse;
import com.fpm2025.user_auth_service.repository.FamilyMemberRepository;
import com.fpm2025.user_auth_service.repository.FamilyRepository;
import com.fpm2025.user_auth_service.repository.UserRepository;
import com.fpm2025.user_auth_service.service.FamilyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FamilyServiceImpl implements FamilyService {

    private final FamilyRepository familyRepository;
    private final FamilyMemberRepository familyMemberRepository;
    private final UserRepository userRepository;
    private final com.fpm2025.user_auth_service.repository.FamilyInvitationRepository familyInvitationRepository;

    @Override
    @Transactional
    public FamilyResponse createFamily(Long userId, CreateFamilyRequest request) {
        UserEntity user = findUser(userId);

        FamilyEntity family = FamilyEntity.builder()
                .name(request.getName())
                .description(request.getDescription())
                .build();
        family = familyRepository.save(family);

        FamilyMemberEntity ownerMember = FamilyMemberEntity.builder()
                .family(family)
                .user(user)
                .role(FamilyRole.OWNER)
                .build();
        familyMemberRepository.save(ownerMember);

        return FamilyResponse.builder()
                .id(family.getId())
                .name(family.getName())
                .description(family.getDescription())
                .createdAt(family.getCreatedAt())
                .currentUserRole(FamilyRole.OWNER.name())
                .build();
    }

    @Override
    public List<FamilyMemberResponse> getFamilyMembers(Long familyId, Long userId) {
        // Validate user belongs to family
        if (!familyMemberRepository.existsByFamilyIdAndUserId(familyId, userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to view members of this family");
        }

        List<FamilyMemberEntity> members = familyMemberRepository.findByFamilyId(familyId);
        return members.stream().map(m -> FamilyMemberResponse.builder()
                .userId(m.getUser().getId())
                .email(m.getUser().getEmail())
                .username(m.getUser().getUsername())
                .avatarUrl(m.getUser().getAvatarUrl())
                .role(m.getRole().name())
                .joinedAt(m.getJoinedAt())
                .build()
        ).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FamilyMemberResponse inviteMember(Long familyId, Long inviterId, InviteMemberRequest request) {
        FamilyEntity family = familyRepository.findById(familyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Family not found"));

        FamilyMemberEntity inviter = familyMemberRepository.findByFamilyIdAndUserId(familyId, inviterId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this family"));
                
        if (inviter.getRole() != FamilyRole.OWNER && inviter.getRole() != FamilyRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Owners and Admins can invite new members");
        }

        FamilyRole role = FamilyRole.valueOf(request.getRole() != null ? request.getRole() : "MEMBER");
        if (role == FamilyRole.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot invite a member as OWNER");
        }

        // Thay vì add trực tiếp, tạo lời mời
        FamilyInvitationEntity invitation = FamilyInvitationEntity.builder()
                .family(family)
                .inviterId(inviterId)
                .inviteeEmail(request.getEmail())
                .role(role)
                .status("PENDING")
                .build();
        
        familyInvitationRepository.save(invitation);
        
        // TODO: Gửi Kafka event cho notification-service để báo cho user
        
        return FamilyMemberResponse.builder()
                .email(request.getEmail())
                .role(invitation.getRole().name())
                .build();
    }

    @Override
    @Transactional
    public void acceptInvitation(Long invitationId, Long userId) {
        UserEntity user = findUser(userId);
        FamilyInvitationEntity invitation = findPendingInvitation(invitationId, user);

        if (familyMemberRepository.existsByFamilyIdAndUserId(invitation.getFamily().getId(), userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already a member of this family");
        }

        // Add to family
        FamilyMemberEntity newMember = FamilyMemberEntity.builder()
                .family(invitation.getFamily())
                .user(user)
                .role(invitation.getRole())
                .joinedAt(LocalDateTime.now())
                .build();

        familyMemberRepository.save(newMember);

        respond(invitation, "ACCEPTED");
    }

    @Override
    @Transactional
    public void rejectInvitation(Long invitationId, Long userId) {
        respond(findPendingInvitation(invitationId, findUser(userId)), "REJECTED");
    }

    @Override
    @Transactional(readOnly = true)
    public List<FamilyInvitationResponse> getUserInvitations(Long userId) {
        return familyInvitationRepository.findByInviteeEmailAndStatus(findUser(userId).getEmail(), "PENDING").stream()
                .map(i -> FamilyInvitationResponse.builder()
                        .id(i.getId())
                        .familyId(i.getFamily().getId())
                        .familyName(i.getFamily().getName())
                        .inviterId(i.getInviterId())
                        .inviteeEmail(i.getInviteeEmail())
                        .role(i.getRole().name())
                        .status(i.getStatus())
                        .createdAt(i.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    private UserEntity findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    // Email lay tu tai khoan dang dang nhap, khong lay tu request
    private FamilyInvitationEntity findPendingInvitation(Long invitationId, UserEntity user) {
        FamilyInvitationEntity invitation = familyInvitationRepository
                .findByIdAndInviteeEmail(invitationId, user.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        if (!"PENDING".equals(invitation.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invitation is already " + invitation.getStatus());
        }
        return invitation;
    }

    private void respond(FamilyInvitationEntity invitation, String status) {
        invitation.setStatus(status);
        invitation.setRespondedAt(LocalDateTime.now());
        familyInvitationRepository.save(invitation);
    }

    @Override
    public List<FamilyResponse> getUserFamilies(Long userId) {
        List<FamilyMemberEntity> memberships = familyMemberRepository.findByUserId(userId);
        
        return memberships.stream().map(m -> FamilyResponse.builder()
                .id(m.getFamily().getId())
                .name(m.getFamily().getName())
                .description(m.getFamily().getDescription())
                .createdAt(m.getFamily().getCreatedAt())
                .currentUserRole(m.getRole().name())
                .build()
        ).collect(Collectors.toList());
    }
}
