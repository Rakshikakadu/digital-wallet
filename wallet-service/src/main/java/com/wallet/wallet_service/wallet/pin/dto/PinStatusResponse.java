// PinStatusResponse.java
package com.wallet.wallet_service.wallet.pin.dto;

import java.time.Instant;

public record PinStatusResponse(boolean pinSet, boolean locked, Instant lockedUntil, int attemptsRemaining) {}