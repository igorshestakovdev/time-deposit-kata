package org.ikigaidigital;

import org.ikigaidigital.api.dto.timedeposit.retrieve.GetTimeDepositsResponse;
import org.ikigaidigital.api.dto.timedeposit.update.UpdateBalancesResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class TimeDepositApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void seed() {

        jdbcTemplate.update("DELETE FROM withdrawals");
        jdbcTemplate.update("DELETE FROM timeDeposits");
        jdbcTemplate.update("""
                INSERT INTO timeDeposits (id, planType, openedDate, lastInterestAppliedDate, balance)
                VALUES (?, ?, ?, ?, ?)
                """, 1, "basic", LocalDate.of(2026, 10, 1), null, new BigDecimal("1000.00"));
        jdbcTemplate.update("INSERT INTO withdrawals (id, timeDepositId, amount, date) VALUES (?, ?, ?, ?)",
                10, 1, new BigDecimal("250.00"), LocalDate.of(2026, 11, 15));
    }

    @Test
    void retrieveReturnsDepositsWithWithdrawals() {

        ResponseEntity<GetTimeDepositsResponse> response = restTemplate
                .withBasicAuth("viewer", "viewer")
                .getForEntity("/api/time-deposits", GetTimeDepositsResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getTimeDeposits()).hasSize(1);
        assertThat(response.getBody().getTimeDeposits().get(0).getId()).isEqualTo(1);
        assertThat(response.getBody().getTimeDeposits().get(0).getBalance()).isEqualByComparingTo("1000.00");
        assertThat(response.getBody().getTimeDeposits().get(0).getWithdrawals()).hasSize(1);
        assertThat(response.getBody().getTimeDeposits().get(0).getWithdrawals().get(0).getAmount())
                .isEqualByComparingTo("250.00");
    }

    @Test
    void updateBalancesAppliesInterestAndPersistsIt() {

        ResponseEntity<UpdateBalancesResponse> response = restTemplate
                .withBasicAuth("operator", "operator")
                .postForEntity("/api/time-deposits/update-balances?date=2026-12-07", null,
                        UpdateBalancesResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getAsOfDate()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(response.getBody().getTimeDeposits().get(0).getBalance()).isEqualByComparingTo("1000.83");

        BigDecimal storedBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM timeDeposits WHERE id = 1", BigDecimal.class);
        LocalDate storedDate = jdbcTemplate.queryForObject(
                "SELECT lastInterestAppliedDate FROM timeDeposits WHERE id = 1", LocalDate.class);

        assertThat(storedBalance).isEqualByComparingTo("1000.83");
        assertThat(storedDate).isEqualTo(LocalDate.of(2026, 12, 7));
    }

    @Test
    void updateBalancesWithoutDateDefaultsToTodayInUtc() {

        LocalDate todayUtc = LocalDate.now(ZoneOffset.UTC);

        ResponseEntity<UpdateBalancesResponse> response = restTemplate
                .withBasicAuth("operator", "operator")
                .postForEntity("/api/time-deposits/update-balances", null, UpdateBalancesResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getAsOfDate()).isEqualTo(todayUtc);
    }

    @Test
    void concurrentUpdatesAreSerializedByTheRowLock() throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<ResponseEntity<UpdateBalancesResponse>> update = () -> {

            start.await(10, TimeUnit.SECONDS);

            return restTemplate
                    .withBasicAuth("operator", "operator")
                    .postForEntity("/api/time-deposits/update-balances?date=2026-12-07", null,
                            UpdateBalancesResponse.class);
        };

        try {

            Future<ResponseEntity<UpdateBalancesResponse>> first = executor.submit(update);
            Future<ResponseEntity<UpdateBalancesResponse>> second = executor.submit(update);
            start.countDown();

            assertThat(first.get(10, TimeUnit.SECONDS).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(second.get(10, TimeUnit.SECONDS).getStatusCode()).isEqualTo(HttpStatus.OK);
        } finally {

            executor.shutdownNow();
        }

        // Two serialized calls each apply one month; without the pessimistic lock the second would overwrite the first.
        BigDecimal storedBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM timeDeposits WHERE id = 1", BigDecimal.class);

        assertThat(storedBalance).isEqualByComparingTo("1001.66");
    }

    @Test
    void requestWithoutCredentialsIsRejected() {

        ResponseEntity<String> response = restTemplate.getForEntity("/api/time-deposits", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void viewerCannotUpdateBalances() {

        ResponseEntity<String> response = restTemplate
                .withBasicAuth("viewer", "viewer")
                .postForEntity("/api/time-deposits/update-balances", null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
