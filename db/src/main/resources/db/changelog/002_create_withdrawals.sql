--liquibase formatted sql

--changeset ikigai:002-create-withdrawals context:schema
CREATE TABLE withdrawals (
    id INTEGER NOT NULL,
    timeDepositId INTEGER NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    date DATE NOT NULL,
    CONSTRAINT pk_withdrawals PRIMARY KEY (id),
    CONSTRAINT fk_withdrawals_timeDeposit FOREIGN KEY (timeDepositId) REFERENCES timeDeposits (id)
);
--rollback DROP TABLE withdrawals;

--changeset ikigai:002-create-withdrawals-index context:schema
CREATE INDEX ix_withdrawals_timeDepositId ON withdrawals (timeDepositId);
--rollback DROP INDEX ix_withdrawals_timeDepositId;
