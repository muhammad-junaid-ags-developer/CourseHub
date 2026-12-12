package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PromoCode represents a promotional discount code stored and synchronized in Firebase Firestore.
 */
data class PromoCode(
  val code: String = "",
  val discountType: String = "PERCENT", // "PERCENT" or "FLAT"
  val discountValue: Double = 0.0,      // e.g. 20.0 for 20% or 1500.0 for PKR 1500 flat off
  val maxTotalUses: Int = 100,          // Maximum allowed global redemptions
  val currentUses: Int = 0,             // Number of times redeemed
  val active: Boolean = true,           // Admin kill-switch
  val usedBy: List<String> = emptyList(), // User IDs or usernames who used this promo code (1 use per account)
  val createdAt: Long = System.currentTimeMillis(),
  val expiresAt: Long = 0L,             // Expiration timestamp in milliseconds; 0L = No expiration
) {
  val isExpired: Boolean
    get() = expiresAt > 0L && System.currentTimeMillis() > expiresAt

  val isExhausted: Boolean
    get() = (currentUses >= maxTotalUses) || isExpired

  fun getExpirationFormatted(): String {
    if (expiresAt <= 0L) return "Never expires"
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(expiresAt))
  }

  fun getExpirationSummary(): String {
    if (expiresAt <= 0L) return "No expiration date"
    val diff = expiresAt - System.currentTimeMillis()
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val dateStr = sdf.format(Date(expiresAt))
    if (diff <= 0) {
      return "Expired on $dateStr"
    }
    val daysRemaining = (diff / (1000 * 60 * 60 * 24)).toInt()
    val hoursRemaining = (diff / (1000 * 60 * 60)).toInt()
    return when {
      daysRemaining > 1 -> "Expires on $dateStr ($daysRemaining days left)"
      daysRemaining == 1 -> "Expires tomorrow ($dateStr)"
      hoursRemaining > 1 -> "Expires today ($hoursRemaining hours left)"
      else -> "Expires shortly"
    }
  }

  fun hasBeenUsedBy(userIdOrName: String): Boolean {
    if (userIdOrName.isBlank()) return false
    return usedBy.any { it.equals(userIdOrName.trim(), ignoreCase = true) }
  }

  /**
   * Calculates the discounted numeric amount given the original price string (e.g. "PKR 12,000" or "$50").
   */
  fun calculateDiscount(priceText: String): Pair<Double, Double> {
    val numericPrice = extractNumericPrice(priceText)
    if (numericPrice <= 0.0) return Pair(0.0, 0.0)

    val discountAmount = when (discountType.uppercase()) {
      "FLAT" -> discountValue.coerceAtMost(numericPrice)
      else -> (numericPrice * (discountValue / 100.0)).coerceAtMost(numericPrice)
    }
    val finalPrice = (numericPrice - discountAmount).coerceAtLeast(0.0)
    return Pair(discountAmount, finalPrice)
  }

  companion object {
    fun extractNumericPrice(priceText: String): Double {
      val digits = priceText.replace(Regex("[^0-9.]"), "")
      return digits.toDoubleOrNull() ?: 0.0
    }
  }
}

sealed class PromoValidationResult {
  data class Valid(
    val promo: PromoCode,
    val discountAmount: Double,
    val finalPrice: Double,
    val message: String,
  ) : PromoValidationResult()

  data class Invalid(val reason: String) : PromoValidationResult()
}
