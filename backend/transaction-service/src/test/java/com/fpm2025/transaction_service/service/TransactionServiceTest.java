package com.fpm2025.transaction_service.service;

import com.fpm2025.domain.dto.request.TransactionRequest;
import com.fpm2025.domain.dto.request.UpdateTransactionRequest;
import com.fpm2025.domain.enums.CategoryType;
import com.fpm2025.grpc.protocol.UpdateBalanceRequest;
import com.fpm2025.grpc.protocol.WalletAccessRequest;
import com.fpm2025.grpc.protocol.WalletAccessResponse;
import com.fpm2025.grpc.protocol.WalletGrpcServiceGrpc;
import com.fpm2025.grpc.protocol.WalletResponse;
import com.fpm2025.grpc.support.ProtoMoney;
import com.fpm2025.transaction_service.entity.TransactionEntity;
import com.fpm2025.transaction_service.repository.TransactionAttachmentRepository;
import com.fpm2025.transaction_service.repository.TransactionRepository;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Goi qua mot gRPC server that, chi thay wallet-service bang ban gia giu so du trong bo nho. */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final Long USER = 1L;
    private static final Long WALLET = 5L;

    @Mock private TransactionRepository transactionRepository;
    @Mock private TransactionAttachmentRepository attachmentRepository;
    @Mock private KafkaTemplate<String, Object> kafkaTemplate;
    @Mock private RabbitTemplate rabbitTemplate;

    private final FakeWalletService walletService = new FakeWalletService();
    private Server server;
    private TransactionService service;

    @BeforeEach
    void setUp() throws IOException {
        server = ServerBuilder.forPort(0).addService(walletService).build().start();
        service = new TransactionService(transactionRepository, kafkaTemplate, rabbitTemplate, attachmentRepository,
                "localhost:" + server.getPort());
        lenient().when(transactionRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        server.shutdownNow();
    }

    private static TransactionRequest expense(String amount) {
        return TransactionRequest.builder().walletId(WALLET).amount(new BigDecimal(amount))
                .type(CategoryType.EXPENSE).transactionDate(LocalDateTime.now()).build();
    }

    private void existingExpense(String amount) {
        when(transactionRepository.findByIdAndUserId(9L, USER)).thenReturn(Optional.of(TransactionEntity.builder()
                .id(9L).userId(USER).walletId(WALLET).amount(new BigDecimal(amount)).type(CategoryType.EXPENSE).build()));
    }

    private static UpdateTransactionRequest newAmount(String amount) {
        UpdateTransactionRequest request = new UpdateTransactionRequest();
        request.setAmount(new BigDecimal(amount));
        return request;
    }

    @Test
    void expensesAreSubtractedExactly() {
        walletService.balance = new BigDecimal("0.30");

        service.createTransaction(USER, expense("0.10"));
        service.createTransaction(USER, expense("0.20"));

        assertThat(walletService.balance).isEqualByComparingTo("0");
    }

    @Test
    void userWithoutWriteAccessCannotCreate() {
        walletService.permission = "READ_ONLY";

        assertThatThrownBy(() -> service.createTransaction(USER, expense("10"))).isInstanceOf(AccessDeniedException.class);

        assertThat(walletService.operations).isEmpty();
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void insufficientBalanceIsReportedAndNothingIsSaved() {
        assertStatus(() -> service.createTransaction(USER, expense("1000.01")), HttpStatus.UNPROCESSABLE_ENTITY);

        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void balanceIsRestoredWhenSavingFails() {
        when(transactionRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("db"));

        assertThatThrownBy(() -> service.createTransaction(USER, expense("100")))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(walletService.operations).containsExactly("SUBTRACT", "ADD");
        assertThat(walletService.balance).isEqualByComparingTo("1000");
    }

    @Test
    void updateSendsOnlyTheDifference() {
        existingExpense("100");

        service.updateTransaction(USER, 9L, newAmount("130"));

        assertThat(walletService.operations).containsExactly("SUBTRACT");
        assertThat(walletService.balance).isEqualByComparingTo("970");
    }

    @Test
    void updateWithSameAmountDoesNotTouchBalance() {
        existingExpense("100");

        service.updateTransaction(USER, 9L, newAmount("100.00"));

        assertThat(walletService.operations).isEmpty();
    }

    @Test
    void updateIsNotSavedWhenWalletServiceFails() {
        existingExpense("100");
        walletService.available = false;

        assertStatus(() -> service.updateTransaction(USER, 9L, newAmount("130")), HttpStatus.SERVICE_UNAVAILABLE);

        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void deleteGivesTheMoneyBack() {
        existingExpense("100");

        service.deleteTransaction(USER, 9L);

        assertThat(walletService.balance).isEqualByComparingTo("1100");
        verify(transactionRepository).delete(any(TransactionEntity.class));
    }

    @Test
    void transactionIsKeptWhenWalletServiceFailsDuringDelete() {
        existingExpense("100");
        walletService.available = false;

        assertStatus(() -> service.deleteTransaction(USER, 9L), HttpStatus.SERVICE_UNAVAILABLE);

        verify(transactionRepository, never()).delete(any(TransactionEntity.class));
    }

    @Test
    void balanceIsRestoredWhenDeleteFails() {
        existingExpense("100");
        doThrow(new DataIntegrityViolationException("db")).when(transactionRepository).flush();

        assertThatThrownBy(() -> service.deleteTransaction(USER, 9L)).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(walletService.balance).isEqualByComparingTo("1000");
    }

    @Test
    void transactionOfAnotherUserIsNotFound() {
        assertStatus(() -> service.getTransaction(2L, 9L), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.deleteTransaction(2L, 9L), HttpStatus.NOT_FOUND);

        assertThat(walletService.operations).isEmpty();
    }

    private static void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }

    private static class FakeWalletService extends WalletGrpcServiceGrpc.WalletGrpcServiceImplBase {

        volatile BigDecimal balance = new BigDecimal("1000");
        volatile String permission = "OWNER";
        volatile boolean available = true;
        final List<String> operations = new CopyOnWriteArrayList<>();

        @Override
        public void validateWalletAccess(WalletAccessRequest request, StreamObserver<WalletAccessResponse> observer) {
            observer.onNext(WalletAccessResponse.newBuilder().setHasAccess(true).setPermissionLevel(permission).build());
            observer.onCompleted();
        }

        @Override
        public void updateBalance(UpdateBalanceRequest request, StreamObserver<WalletResponse> observer) {
            if (!available) {
                observer.onError(Status.UNAVAILABLE.asRuntimeException());
                return;
            }
            BigDecimal amount = ProtoMoney.toBigDecimal(request.getAmount());
            BigDecimal updated = "ADD".equals(request.getOperation()) ? balance.add(amount) : balance.subtract(amount);
            if (updated.signum() < 0) {
                observer.onError(Status.FAILED_PRECONDITION.asRuntimeException());
                return;
            }
            balance = updated;
            operations.add(request.getOperation());
            observer.onNext(WalletResponse.newBuilder().setId(request.getWalletId()).build());
            observer.onCompleted();
        }
    }
}
