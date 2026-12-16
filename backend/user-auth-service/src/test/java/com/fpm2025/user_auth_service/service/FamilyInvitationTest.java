package com.fpm2025.user_auth_service.service;

import com.fpm2025.user_auth_service.entity.FamilyEntity;
import com.fpm2025.user_auth_service.entity.FamilyInvitationEntity;
import com.fpm2025.user_auth_service.entity.FamilyMemberEntity;
import com.fpm2025.user_auth_service.entity.FamilyRole;
import com.fpm2025.user_auth_service.entity.UserEntity;
import com.fpm2025.user_auth_service.payload.request.InviteMemberRequest;
import com.fpm2025.user_auth_service.repository.FamilyInvitationRepository;
import com.fpm2025.user_auth_service.repository.FamilyMemberRepository;
import com.fpm2025.user_auth_service.repository.FamilyRepository;
import com.fpm2025.user_auth_service.repository.UserRepository;
import com.fpm2025.user_auth_service.service.imp.FamilyServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FamilyInvitationTest {

    private static final long INVITEE = 2L;
    private static final long STRANGER = 3L;
    private static final long INVITATION = 10L;

    @Mock private FamilyRepository familyRepository;
    @Mock private FamilyMemberRepository familyMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private FamilyInvitationRepository familyInvitationRepository;
    @InjectMocks private FamilyServiceImpl familyService;

    private FamilyInvitationEntity invitation;

    @BeforeEach
    void setUp() {
        invitation = FamilyInvitationEntity.builder()
                .id(INVITATION)
                .family(FamilyEntity.builder().id(1L).name("Nha An").build())
                .inviterId(1L)
                .inviteeEmail("invitee@example.com")
                .role(FamilyRole.MEMBER)
                .build();
        lenient().when(userRepository.findById(INVITEE)).thenReturn(Optional.of(
                UserEntity.builder().id(INVITEE).email("invitee@example.com").build()));
        lenient().when(userRepository.findById(STRANGER)).thenReturn(Optional.of(
                UserEntity.builder().id(STRANGER).email("stranger@example.com").build()));
        lenient().when(familyInvitationRepository.findByIdAndInviteeEmail(INVITATION, "invitee@example.com"))
                .thenReturn(Optional.of(invitation));
    }

    @Test
    void inviteeCanAccept() {
        familyService.acceptInvitation(INVITATION, INVITEE);

        assertThat(invitation.getStatus()).isEqualTo("ACCEPTED");
        verify(familyMemberRepository).save(any(FamilyMemberEntity.class));
    }

    @Test
    void strangerCanNeitherAcceptNorReject() {
        assertStatus(() -> familyService.acceptInvitation(INVITATION, STRANGER), HttpStatus.NOT_FOUND);
        assertStatus(() -> familyService.rejectInvitation(INVITATION, STRANGER), HttpStatus.NOT_FOUND);

        assertThat(invitation.getStatus()).isEqualTo("PENDING");
        verify(familyMemberRepository, never()).save(any());
    }

    @Test
    void answeredInvitationCannotBeAnsweredAgain() {
        familyService.rejectInvitation(INVITATION, INVITEE);

        assertStatus(() -> familyService.acceptInvitation(INVITATION, INVITEE), HttpStatus.CONFLICT);
    }

    @Test
    void listUsesEmailOfTheLoggedInUser() {
        when(familyInvitationRepository.findByInviteeEmailAndStatus("invitee@example.com", "PENDING"))
                .thenReturn(List.of(invitation));

        assertThat(familyService.getUserInvitations(INVITEE)).singleElement()
                .satisfies(i -> assertThat(i.getFamilyName()).isEqualTo("Nha An"));
        assertThat(familyService.getUserInvitations(STRANGER)).isEmpty();
    }

    @Test
    void nobodyCanBeInvitedAsOwner() {
        when(familyRepository.findById(1L)).thenReturn(Optional.of(invitation.getFamily()));
        when(familyMemberRepository.findByFamilyIdAndUserId(1L, 1L)).thenReturn(Optional.of(
                FamilyMemberEntity.builder().role(FamilyRole.OWNER).build()));
        InviteMemberRequest request = new InviteMemberRequest();
        request.setEmail("x@example.com");
        request.setRole("OWNER");

        assertStatus(() -> familyService.inviteMember(1L, 1L, request), HttpStatus.BAD_REQUEST);
    }

    private static void assertStatus(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }
}
