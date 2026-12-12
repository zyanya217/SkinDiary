package app.skindiary.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 已過期超過這麼多天就不再通知（保養櫃裡本來就會標示已過期） */
const val EXPIRED_NOTIFY_DAYS = 7L

enum class ReminderType {
    /** 30 天內到期 */
    SOON,

    /** 到期當天或剛過期 */
    EXPIRED,
}

data class Reminder(val product: Product, val type: ReminderType) {
    val key: String
        get() = reminderKey(product.id, type, requireNotNull(product.expiryDate))
}

/** 包含期限日期：改了期限就會重新提醒 */
fun reminderKey(productId: Long, type: ReminderType, expiry: LocalDate): String =
    "$productId:${type.name}:${expiry.toEpochDay()}"

/** 今天該通知、而且還沒通知過的產品；每瓶每種提醒只通知一次 */
fun dueReminders(products: List<Product>, today: LocalDate, sent: Set<String>): List<Reminder> =
    products.mapNotNull { product ->
        val expiry = product.expiryDate ?: return@mapNotNull null
        val daysLeft = ChronoUnit.DAYS.between(today, expiry)
        val type = when {
            daysLeft < -EXPIRED_NOTIFY_DAYS -> return@mapNotNull null
            daysLeft <= 0 -> ReminderType.EXPIRED
            daysLeft <= EXPIRING_SOON_DAYS -> ReminderType.SOON
            else -> return@mapNotNull null
        }
        Reminder(product, type).takeIf { it.key !in sent }
    }

/** 只留下還對得上現有產品和期限的紀錄，避免越存越多 */
fun pruneSent(sent: Set<String>, products: List<Product>): Set<String> {
    val valid = products.flatMap { product ->
        val expiry = product.expiryDate ?: return@flatMap emptyList()
        ReminderType.entries.map { reminderKey(product.id, it, expiry) }
    }.toSet()
    return sent.filter { it in valid }.toSet()
}
