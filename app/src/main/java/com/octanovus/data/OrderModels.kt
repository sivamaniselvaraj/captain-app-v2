package com.octanovus.data

import org.json.JSONObject
import java.time.Instant

/**
 * One order step from GET /api/overdue-thresholds: new, preparing, ready, served.
 * The phone uses [isFinal] to know when an item is done, not a fixed step name.
 */
data class OrderStep(
    val code: String,
    val name: String,
    val color: String,
    val sortOrder: Int,
    val isFinal: Boolean,
    /** Whether a change to this step should raise a notification for the waiter. */
    val notifyWaiter: Boolean = true,
)

fun JSONObject.toSteps(): List<OrderStep> {
    val array = optJSONArray("steps") ?: return emptyList()
    val list = ArrayList<OrderStep>(array.length())
    for (i in 0 until array.length()) {
        val s = array.optJSONObject(i) ?: continue
        val code = s.optString("code")
        if (code.isBlank()) continue
        list += OrderStep(
            code = code,
            name = s.optString("name").ifBlank { code },
            color = s.optString("color"),
            sortOrder = s.optInt("sortOrder", i),
            isFinal = s.optBoolean("isFinal", false),
            notifyWaiter = s.optBoolean("notifyWaiter", true),
        )
    }
    return list.sortedBy { it.sortOrder }
}

/** One item of an order placed by this device. */
data class OrderItem(
    val id: String,
    val name: String,
    val quantity: Int,
    /** Step code: new, preparing, ready or served. */
    val step: String,
    /** The kitchen note for this dish. Empty when there is none. */
    val note: String = "",
)

/** Dish steps that mean the dish no longer waits for the waiter, besides the desktop's final steps. */
private val DONE_STEPS = setOf("served", "cancelled")

/**
 * True while the order still has a dish to bring to the table. Served and cancelled dishes do not
 * count, so an order stops being late the moment its last live dish is served.
 * [finalCodes] are the step codes the desktop marks `isFinal`.
 */
fun MyOrder.hasDishesToServe(finalCodes: Set<String>): Boolean {
    fun done(step: String) = step in finalCodes || step.lowercase() in DONE_STEPS
    return if (items.isEmpty()) !done(step) else items.any { !done(it.step) }
}

/** An order this device placed, from GET /api/orders/mine. */
data class MyOrder(
    val orderId: String,
    val orderNumber: String,
    val tableId: String,
    val tableNumber: String,
    val floor: String,
    /** True for a takeaway order. It has no table. */
    val isTakeaway: Boolean = false,
    /** Takeaway only: the table it is for, read from the order notes. Null when not stated. */
    val deliverTo: String? = null,
    /** When the order was placed. The overdue clock starts here. */
    val placedAt: Instant?,
    val step: String,
    val total: Double,
    val items: List<OrderItem>,
    /** The order's instruction for the kitchen, without the "Takeaway for Table N" line. */
    val notes: String = "",
)

/**
 * PROPOSED reply of `GET /api/orders/mine` (to be confirmed by the desktop team):
 * { "orders": [ { "orderId", "orderNumber", "tableId", "tableNumber", "floor", "placedAt",
 *                 "step", "total",
 *                 "items": [ { "id", "name", "quantity", "step" } ] } ] }
 * The desktop lists orders until the table is settled, and keeps served items in the list.
 */
/** The order notes without the "Takeaway for Table N" line the app adds for takeaway. */
private fun kitchenNotes(notes: String): String =
    notes.lines()
        .filterNot { Regex("^Takeaway for Table .+$", RegexOption.IGNORE_CASE).matches(it.trim()) }
        .joinToString("\n")
        .trim()

/** Reads "Takeaway for Table 4" back from the order notes. */
private fun deliveryTableFrom(notes: String): String? =
    Regex("^Takeaway for Table (.+)$", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))
        .find(notes)?.groupValues?.get(1)?.trim()?.ifBlank { null }

private fun JSONObject.text(key: String): String =
    if (isNull(key)) "" else optString(key).trim()

fun JSONObject.toMyOrders(): List<MyOrder> {
    val array = optJSONArray("orders") ?: return emptyList()
    val list = ArrayList<MyOrder>(array.length())
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val orderId = o.text("orderId")
        if (orderId.isBlank()) continue
        // org.json turns a JSON null into the text "null", so nulls are read as blank here.
        val rawTableId = o.text("tableId")
        val orderType = o.text("orderType").replace("-", "").replace(" ", "")
        val takeaway = orderType.equals("takeaway", ignoreCase = true) || rawTableId.isBlank()
        val tableId = if (takeaway) "takeaway-$orderId" else rawTableId
        val orderStep = o.optString("step")
        val items = ArrayList<OrderItem>()
        val itemArray = o.optJSONArray("items")
        if (itemArray != null) {
            for (j in 0 until itemArray.length()) {
                val it = itemArray.optJSONObject(j) ?: continue
                items += OrderItem(
                    id = it.optString("id").ifBlank { "$orderId-$j" },
                    name = it.optString("name").ifBlank { "Item" },
                    quantity = it.optInt("quantity", 1),
                    // The desktop sends the dish's kitchen step as `status` (older builds: `step`).
                    step = it.text("status").ifBlank { it.text("step") }.ifBlank { orderStep },
                    note = it.text("note"),
                )
            }
        }
        list += MyOrder(
            orderId = orderId,
            orderNumber = o.text("orderNumber").ifBlank { "?" },
            tableId = tableId,
            tableNumber = if (takeaway) TableInfo.TAKEAWAY_LABEL else o.text("tableNumber").ifBlank { "?" },
            floor = if (takeaway) "" else o.text("floor"),
            isTakeaway = takeaway,
            deliverTo = if (takeaway) deliveryTableFrom(o.text("notes")) else null,
            placedAt = (o.text("createdAt").ifBlank { o.text("placedAt") }).takeIf { it.isNotBlank() }?.let(::parseInstant),
            step = orderStep,
            total = o.optDouble("total", 0.0).let { v -> if (v.isNaN()) 0.0 else v },
            items = items,
            notes = kitchenNotes(o.text("notes")),
        )
    }
    return list
}

/** One order in full, from GET /api/order/{orderId}. Dishes carry no kitchen step there. */
data class OrderDetail(
    val orderNumber: String,
    val placedAt: Instant?,
    val items: List<OrderItem>,
)

fun JSONObject.toOrderDetail(): OrderDetail {
    val items = ArrayList<OrderItem>()
    val array = optJSONArray("items")
    if (array != null) {
        for (j in 0 until array.length()) {
            val it = array.optJSONObject(j) ?: continue
            items += OrderItem(
                id = it.text("id").ifBlank { "item-$j" },
                name = it.text("name").ifBlank { "Item" },
                quantity = it.optInt("quantity", 1),
                step = "",
                note = it.text("specialInstructions"),
            )
        }
    }
    return OrderDetail(
        orderNumber = text("orderNumber").ifBlank { "?" },
        placedAt = text("createdAt").takeIf { it.isNotBlank() }?.let(::parseInstant),
        items = items,
    )
}
