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

import lombok.experimental.UtilityClass;

/**
 * Nobody should have to reconnect by hand because of the verification. Players for whom there is no other way
 * (their version is newer than Sonar, or too old to be transferred back) join without it instead,
 * as long as there are only a few of them every minute.
 */
@UtilityClass
public class UnverifiedJoins {
  private final int MAXIMUM_PER_MINUTE = 20;

  private long currentMinute;
  private int joins;

  public synchronized boolean tryJoin() {
    final long minute = System.currentTimeMillis() / 60_000L;
    if (minute != currentMinute) {
      currentMinute = minute;
      joins = 0;
    }
    if (joins >= MAXIMUM_PER_MINUTE) {
      return false;
    }
    joins++;
    return true;
  }
}
