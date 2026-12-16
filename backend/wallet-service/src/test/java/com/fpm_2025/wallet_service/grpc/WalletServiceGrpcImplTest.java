package com.fpm_2025.wallet_service.grpc;

import com.fpm2025.grpc.protocol.Money;
import com.fpm2025.grpc.protocol.UpdateBalanceRequest;
import com.fpm2025.grpc.protocol.WalletResponse;
import com.fpm_2025.wallet_service.entity.WalletEntity;
import com.fpm_2025.wallet_service.repository.WalletPermissionRepository;
import com.fpm_2025.wallet_service.repository.WalletRepository;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WalletServiceGrpcImplTest {

    @Mock private WalletRepository walletRepository;
    @Mock private WalletPermissionRepository walletPermissionRepository;
    @Mock private StreamObserver<WalletResponse> observer;

    private WalletServiceGrpcImpl service;
    private WalletEntity wallet;

    @BeforeEach
    void setUp() {
        service = new WalletServiceGrpcImpl(walletRepository, walletPermissionRepository);
        wallet = WalletEntity.builder().id(1L).userId(1L).name("Vi").balance(new BigDecimal("0.30")).build();
        lenient().when(walletRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(wallet));
        lenient().when(walletRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private void update(long walletId, String operation, String amount) {
        service.updateBalance(UpdateBalanceRequest.newBuilder()
                .setWalletId(walletId)
                .setOperation(operation)
                .setAmount(Money.newBuilder().setAmount(amount).setCurrency("VND"))
                .build(), observer);
    }

    @Test
    void subtractIsExact() {
        update(1L, "SUBTRACT", "0.10");

        ArgumentCaptor<WalletResponse> response = ArgumentCaptor.forClass(WalletResponse.class);
        verify(observer).onNext(response.capture());
        assertThat(response.getValue().getBalance().getAmount()).isEqualTo("0.20");
    }

    @ParameterizedTest
    @CsvSource({
            "1, SUBTRACT, 0.31, FAILED_PRECONDITION",
            "9, ADD, 1, NOT_FOUND",
            "1, ADD, -1, INVALID_ARGUMENT",
            "1, ADD, '', INVALID_ARGUMENT",
            "1, MULTIPLY, 2, INVALID_ARGUMENT",
    })
    void rejectsBadRequestWithoutTouchingBalance(long walletId, String operation, String amount, Status.Code expected) {
        update(walletId, operation, amount);

        ArgumentCaptor<Throwable> error = ArgumentCaptor.forClass(Throwable.class);
        verify(observer).onError(error.capture());
        assertThat(Status.fromThrowable(error.getValue()).getCode()).isEqualTo(expected);
        assertThat(wallet.getBalance()).isEqualByComparingTo("0.30");
        verify(walletRepository, never()).save(any());
    }
}
