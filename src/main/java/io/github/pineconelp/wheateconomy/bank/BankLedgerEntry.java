package io.github.pineconelp.wheateconomy.bank;

import java.util.UUID;

public record BankLedgerEntry(
    LedgerEntryType type,
    int balanceChange,
    int balanceAfter,
    UUID targetPlayerId,
    long createdAt) {
}
