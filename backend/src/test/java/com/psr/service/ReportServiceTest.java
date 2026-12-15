package com.psr.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.psr.dto.CreateReportRequest;
import com.psr.dto.ReportPageResponse;
import com.psr.dto.ReportResponse;
import com.psr.entity.Report;
import com.psr.entity.ReportStatusHistory;
import com.psr.repository.ReportRepository;
import com.psr.repository.ReportStatusHistoryRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private ReportStatusHistoryRepository historyRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private PlatformTransactionManager transactionManager;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(reportRepository, historyRepository, jdbcTemplate, transactionManager);
    }

    @Test
    void createUsesDemoDestinationAndRecordsResidentHistory() {
        startTransactions();
        when(jdbcTemplate.queryForList(
            "SELECT id FROM authority WHERE service_category = ?", Long.class, "roads"))
            .thenReturn(List.of(3L));
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> {
            Report report = invocation.getArgument(0);
            ReflectionTestUtils.setField(report, "id", 12L);
            return report;
        });

        ReportResponse response = reportService.create(7L, request(new BigDecimal("-3.1"), true));

        assertEquals("SUBMITTED", response.status());
        assertTrue(response.publicReference().matches("[0-9a-f]{32}"));
        ArgumentCaptor<ReportStatusHistory> history = ArgumentCaptor.forClass(ReportStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(12L, ReflectionTestUtils.getField(history.getValue(), "reportId"));
        assertEquals(7L, ReflectionTestUtils.getField(history.getValue(), "changedByResidentId"));
        assertNotNull(ReflectionTestUtils.getField(history.getValue(), "changedAt"));
    }

    @Test
    void explicitContactConsentIsSavedWithTheReport() {
        startTransactions();
        when(jdbcTemplate.queryForList("SELECT id FROM authority WHERE service_category = ?", Long.class, "roads"))
            .thenReturn(List.of(3L));
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> {
            Report report = invocation.getArgument(0);
            ReflectionTestUtils.setField(report, "id", 12L);
            return report;
        });
        var request = new CreateReportRequest("roads", "Road damage", "A damaged road", "Near market",
            new BigDecimal("-3.1"), new BigDecimal("36.7"), "manual_entry", null, null,
            true, true, "demo-v1", true);
        assertTrue(reportService.create(7L, request).contactAvailable());
    }

    @Test
    void repeatedRequestReturnsTheExistingReportAndRejectsChangedContent() {
        startTransactions();
        String key = "12345678-1234-1234-1234-123456789abc";
        var request = request(new BigDecimal("-3.1"), true);
        when(jdbcTemplate.queryForList("SELECT id FROM authority WHERE service_category = ?", Long.class, "roads"))
            .thenReturn(List.of(3L));
        var saved = new java.util.concurrent.atomic.AtomicReference<Report>();
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> {
            Report report = invocation.getArgument(0);
            ReflectionTestUtils.setField(report, "id", 12L);
            saved.set(report);
            return report;
        });
        var first = reportService.create(7L, request, key);
        when(reportRepository.findByResidentIdAndRequestKey(7L, key))
            .thenReturn(java.util.Optional.of(saved.get()));
        var retry = reportService.create(7L, request, key);
        assertEquals(first.publicReference(), retry.publicReference());
        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.2"), true), key));
        verify(reportRepository, times(1)).saveAndFlush(any(Report.class));
        verify(historyRepository, times(1)).save(any(ReportStatusHistory.class));
    }

    @Test
    void rejectsMissingCoordinatesAndConsent() {
        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, request(null, true)));
        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.1"), false)));
        verify(reportRepository, never()).saveAndFlush(any(Report.class));
    }

    @Test
    void rejectsLocationCaptureTimesOutsideMysqlTimestampRangeOrTooFarInFuture() {
        CreateReportRequest beforeMysqlRange = requestAt(Instant.parse("1969-12-31T23:59:59Z"));
        CreateReportRequest afterMysqlRange = requestAt(Instant.parse("2038-01-19T03:14:08Z"));
        CreateReportRequest future = requestAt(Instant.now().plusSeconds(6 * 60));

        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, beforeMysqlRange));
        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, afterMysqlRange));
        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, future));
        verify(reportRepository, never()).saveAndFlush(any(Report.class));
    }

    @Test
    void rejectsAmbiguousDemoRouting() {
        startTransactions();
        when(jdbcTemplate.queryForList(
            "SELECT id FROM authority WHERE service_category = ?", Long.class, "roads"))
            .thenReturn(List.of(3L, 4L));
        assertThrows(ReportService.ReportRequestException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.1"), true)));
        verify(reportRepository, never()).saveAndFlush(any(Report.class));
    }

    @Test
    void referenceCollisionRollsBackBeforeRetryingInANewTransaction() {
        startTransactions();
        routeRoads();
        ReflectionTestUtils.setField(reportService, "random", new SecureRandom() {
            private int nextValue;

            @Override
            public void nextBytes(byte[] bytes) {
                Arrays.fill(bytes, (byte) ++nextValue);
            }
        });
        when(reportRepository.saveAndFlush(any(Report.class)))
            .thenThrow(integrityFailure("report.uq_report_public_reference", 1062))
            .thenAnswer(invocation -> {
                Report report = invocation.getArgument(0);
                ReflectionTestUtils.setField(report, "id", 12L);
                return report;
            });

        reportService.create(7L, request(new BigDecimal("-3.1"), true));

        ArgumentCaptor<TransactionStatus> rolledBack = ArgumentCaptor.forClass(TransactionStatus.class);
        ArgumentCaptor<TransactionStatus> committed = ArgumentCaptor.forClass(TransactionStatus.class);
        ArgumentCaptor<TransactionDefinition> definitions = ArgumentCaptor.forClass(TransactionDefinition.class);
        ArgumentCaptor<Report> attempts = ArgumentCaptor.forClass(Report.class);
        InOrder order = inOrder(transactionManager, reportRepository);
        order.verify(transactionManager).getTransaction(definitions.capture());
        order.verify(reportRepository).saveAndFlush(attempts.capture());
        order.verify(transactionManager).rollback(rolledBack.capture());
        order.verify(transactionManager).getTransaction(definitions.capture());
        order.verify(reportRepository).saveAndFlush(attempts.capture());
        order.verify(transactionManager).commit(committed.capture());
        assertTrue(rolledBack.getValue() != committed.getValue());
        assertNotEquals(attempts.getAllValues().get(0).getPublicReference(),
            attempts.getAllValues().get(1).getPublicReference());
        assertTrue(definitions.getAllValues().stream().allMatch(
            definition -> definition.getPropagationBehavior() == TransactionDefinition.PROPAGATION_REQUIRES_NEW));
        verify(historyRepository, times(1)).save(any(ReportStatusHistory.class));
    }

    @Test
    void unrelatedIntegrityFailureIsNotRetried() {
        startTransactions();
        routeRoads();
        DataIntegrityViolationException failure = integrityFailure("report.other_constraint", 1062);
        when(reportRepository.saveAndFlush(any(Report.class))).thenThrow(failure);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.1"), true))));
        verify(reportRepository, times(1)).saveAndFlush(any(Report.class));
        verify(transactionManager, times(1)).rollback(any(TransactionStatus.class));
        verify(historyRepository, never()).save(any(ReportStatusHistory.class));
    }

    @Test
    void namedConstraintWithAnotherMysqlErrorIsNotRetried() {
        startTransactions();
        routeRoads();
        DataIntegrityViolationException failure = integrityFailure("report.uq_report_public_reference", 1452);
        when(reportRepository.saveAndFlush(any(Report.class))).thenThrow(failure);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.1"), true))));
        verify(reportRepository, times(1)).saveAndFlush(any(Report.class));
        verify(transactionManager, times(1)).rollback(any(TransactionStatus.class));
    }

    @Test
    void repeatedReferenceCollisionsPropagateTheLastDatabaseFailure() {
        startTransactions();
        routeRoads();
        DataIntegrityViolationException failure = integrityFailure("report.uq_report_public_reference", 1062);
        when(reportRepository.saveAndFlush(any(Report.class))).thenThrow(failure);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.1"), true))));
        verify(reportRepository, times(3)).saveAndFlush(any(Report.class));
        verify(transactionManager, times(3)).rollback(any(TransactionStatus.class));
        verify(historyRepository, never()).save(any(ReportStatusHistory.class));
    }

    @Test
    void historyFailureDoesNotRetryReportCreation() {
        startTransactions();
        routeRoads();
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> {
            Report report = invocation.getArgument(0);
            ReflectionTestUtils.setField(report, "id", 12L);
            return report;
        });
        DataIntegrityViolationException failure = integrityFailure("report.uq_report_public_reference", 1062);
        when(historyRepository.save(any(ReportStatusHistory.class))).thenThrow(failure);

        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
            () -> reportService.create(7L, request(new BigDecimal("-3.1"), true))));
        verify(reportRepository, times(1)).saveAndFlush(any(Report.class));
        verify(transactionManager, times(1)).rollback(any(TransactionStatus.class));
    }

    @Test
    void listQueriesOnlyTheSignedInResident() {
        Report inProgress = mock(Report.class);
        Report legacyWithoutStatus = mock(Report.class);
        when(inProgress.getStatus()).thenReturn("in_progress");
        when(reportRepository.findByResidentId(eq(7L), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(inProgress, legacyWithoutStatus)));
        ReportPageResponse response = reportService.findMine(7L, 0, 10);
        assertEquals("IN_PROGRESS", response.content().get(0).status());
        assertNull(response.content().get(1).status());
        verify(reportRepository).findByResidentId(eq(7L), any(Pageable.class));
    }

    private void startTransactions() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
            .thenAnswer(invocation -> new SimpleTransactionStatus());
    }

    private void routeRoads() {
        when(jdbcTemplate.queryForList(
            "SELECT id FROM authority WHERE service_category = ?", Long.class, "roads"))
            .thenReturn(List.of(3L));
    }

    private DataIntegrityViolationException integrityFailure(String constraint, int errorCode) {
        SQLException sqlException = new SQLException("Database constraint failure", "23000", errorCode);
        return new DataIntegrityViolationException("Database constraint failure",
            new ConstraintViolationException("Database constraint failure", sqlException, constraint));
    }

    private CreateReportRequest request(BigDecimal latitude, boolean consent) {
        return new CreateReportRequest(
            "roads", "Road damage", "A damaged road", "Near the demo landmark",
            latitude, new BigDecimal("36.7"), "manual_entry", null, null,
            true, consent, "demo-v1");
    }

    private CreateReportRequest requestAt(Instant capturedAt) {
        return new CreateReportRequest(
            "roads", "Road damage", "A damaged road", "Near the demo landmark",
            new BigDecimal("-3.1"), new BigDecimal("36.7"), "browser_geolocation", 10,
            capturedAt, true, true, "demo-v1");
    }
}
