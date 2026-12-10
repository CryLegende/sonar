/*
 * Copyright (C) 2025 Sonar Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package xyz.jonesdev.sonar.common.verification;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import xyz.jonesdev.sonar.api.Sonar;
import xyz.jonesdev.sonar.api.database.model.VerifiedPlayer;

import java.time.Duration;

/**
 * Sonar can only verify the Minecraft versions it knows. A player using a newer release has to reconnect once
 * with the same username and IP address instead, and only a limited number of them can join every minute.
 * It doesn't depend on any packet, so it keeps working with every release.
 */
@UtilityClass
public class NewerVersionCheck {
  private final int MAXIMUM_JOINS_PER_MINUTE = 20;

  private final Cache<String, Boolean> WAITING = Caffeine.newBuilder()
    .maximumSize(10_000)
    .expireAfterWrite(Duration.ofMinutes(2))
    .build();

  private long currentMinute;
  private int joins;

  public enum Result {
    RECONNECT, TOO_MANY_JOINS, PASSED
  }

  public @NotNull Result check(final @NotNull String fingerprint) {
    if (WAITING.getIfPresent(fingerprint) == null) {
      WAITING.put(fingerprint, true);
      return Result.RECONNECT;
    }
    if (!tryJoin()) {
      return Result.TOO_MANY_JOINS;
    }
    WAITING.invalidate(fingerprint);
    // The player can rejoin like any other verified player
    Sonar.get0().getVerifiedPlayerController().add(new VerifiedPlayer(fingerprint, System.currentTimeMillis()));
    return Result.PASSED;
  }

  private synchronized boolean tryJoin() {
    final long minute = System.currentTimeMillis() / 60_000L;
    if (minute != currentMinute) {
      currentMinute = minute;
      joins = 0;
    }
    if (joins >= MAXIMUM_JOINS_PER_MINUTE) {
      return false;
    }
    joins++;
    return true;
  }
}
