package com.fpm2025.user_auth_service.payload.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FamilyInvitationResponse {
    private Long id;
    private Long familyId;
    private String familyName;
    private Long inviterId;
    private String inviteeEmail;
    private String role;
    private String status;
    private LocalDateTime createdAt;
}
