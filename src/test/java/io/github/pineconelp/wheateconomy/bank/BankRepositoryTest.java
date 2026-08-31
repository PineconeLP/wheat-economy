package io.github.pineconelp.wheateconomy.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.pineconelp.wheateconomy.support.EconomyTest;

class BankRepositoryTest extends EconomyTest {
  @Test
  void getTopAccounts_ordersByBalanceDescending() throws SQLException {
    UUID richest = UUID.randomUUID();
    UUID middle = UUID.randomUUID();
    UUID poorest = UUID.randomUUID();

    seedBalance(middle, 500);
    seedBalance(richest, 1000);
    seedBalance(poorest, 10);

    List<BankAccount> top = new BankRepository(testDataSource()).getTopAccounts(10);

    assertEquals(3, top.size());
    assertEquals(richest, top.get(0).getPlayerId());
    assertEquals(1000, top.get(0).getBalance());
    assertEquals(middle, top.get(1).getPlayerId());
    assertEquals(poorest, top.get(2).getPlayerId());
  }

  @Test
  void getTopAccounts_respectsLimit() throws SQLException {
    for (int i = 0; i < 5; i++) {
      seedBalance(UUID.randomUUID(), (i + 1) * 100);
    }

    List<BankAccount> top = new BankRepository(testDataSource()).getTopAccounts(3);

    assertEquals(3, top.size());
    assertEquals(500, top.get(0).getBalance());
    assertEquals(400, top.get(1).getBalance());
    assertEquals(300, top.get(2).getBalance());
  }

  @Test
  void getHistoryByPlayerId_returnsNewestEntriesUpToLimit() throws SQLException {
    UUID playerId = UUID.randomUUID();
    BankRepository repository = new BankRepository(testDataSource());

    for (int i = 1; i <= 105; i++) {
      repository.depositByPlayerId(playerId, i, LedgerEntryType.DEPOSIT);
    }

    List<BankLedgerEntry> history = repository.getHistoryByPlayerId(playerId, 100);

    assertEquals(100, history.size());
    assertEquals(105, history.get(0).balanceChange());
    assertEquals(6, history.get(99).balanceChange());
  }

  @Test
  void getTotalBalance_sumsEveryAccount() throws SQLException {
    seedBalance(UUID.randomUUID(), 1_000);
    seedBalance(UUID.randomUUID(), 2_500);

    long total = new BankRepository(testDataSource()).getTotalBalance();

    assertEquals(3_500, total);
  }
}
