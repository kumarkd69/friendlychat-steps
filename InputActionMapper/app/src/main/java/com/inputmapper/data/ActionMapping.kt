package com.inputmapper.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single trigger -> tap mapping.
 *
 * When the mapped [triggerType] mouse button is detected, the service dispatches a tap at
 * ([coordinateX], [coordinateY]).
 */
@Entity(tableName = "action_mappings")
data class ActionMapping(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "trigger_type")
    val triggerType: String,

    @ColumnInfo(name = "coordinate_x")
    val coordinateX: Int,

    @ColumnInfo(name = "coordinate_y")
    val coordinateY: Int,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,
)

/** Supported trigger types. Stored as the [storageValue] string in the DB. */
enum class TriggerType(val storageValue: String) {
    LEFT_CLICK("left_click"),
    RIGHT_CLICK("right_click"),
    MIDDLE_CLICK("middle_click");

    companion object {
        fun fromStorage(value: String): TriggerType =
            entries.firstOrNull { it.storageValue == value } ?: LEFT_CLICK
    }
}
