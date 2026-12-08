--liquibase formatted sql

--changeset ikigai:003-seed-demo-time-deposits context:demo
INSERT INTO timeDeposits (id, planType, openedDate, lastInterestAppliedDate, balance) VALUES
    (1, 'basic', '2026-10-01', NULL, 10000.00),
    (2, 'student', '2026-09-01', NULL, 5000.00),
    (3, 'premium', '2026-11-01', NULL, 20000.00),
    (4, 'basic', '2026-12-01', NULL, 1000.00),
    (5, 'student', '2025-01-01', NULL, 2500.00),
    (6, 'supersaver', '2026-01-01', NULL, 750.00);
--rollback DELETE FROM timeDeposits WHERE id IN (1, 2, 3, 4, 5, 6);

--changeset ikigai:003-seed-demo-withdrawals context:demo
INSERT INTO withdrawals (id, timeDepositId, amount, date) VALUES
    (1, 1, 250.00, '2026-11-15'),
    (2, 3, 500.00, '2026-11-20');
--rollback DELETE FROM withdrawals WHERE id IN (1, 2);
