--liquibase formatted sql

--changeset ikigai:001-create-time-deposits context:schema
CREATE TABLE timeDeposits (
    id INTEGER NOT NULL,
    planType VARCHAR(32) NOT NULL,
    openedDate DATE NOT NULL,
    lastInterestAppliedDate DATE,
    balance DECIMAL(19, 2) NOT NULL,
    CONSTRAINT pk_timeDeposits PRIMARY KEY (id)
);
--rollback DROP TABLE timeDeposits;
