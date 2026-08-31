package io.github.pineconelp.wheateconomy.commands;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import io.github.pineconelp.wheateconomy.support.EconomyTest;

class BankTotalTest extends EconomyTest {
  @Test
  void total_isAvailableToRegularPlayersAndShowsAllBalances() throws Exception {
    PlayerMock player = addPlayer();
    seedBalance(player.getUniqueId(), 1_000);
    seedBalance(UUID.randomUUID(), 2_500);

    player.performCommand("bank total");
    drainScheduler();

    boolean sawTotal = false;
    String message;
    while ((message = player.nextMessage()) != null) {
      if (message.contains("3,500")) {
        sawTotal = true;
        break;
      }
    }

    assertTrue(sawTotal);
  }
}
