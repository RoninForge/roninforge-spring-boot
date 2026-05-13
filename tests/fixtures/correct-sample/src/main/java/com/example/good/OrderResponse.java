// Correct sample. Response DTO record.
package com.example.good;

import java.time.Instant;

public record OrderResponse(long id, String sku, int quantity, Instant createdAt) {}
