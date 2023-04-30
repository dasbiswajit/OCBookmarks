package org.schabi.ocbookmarks.database

import androidx.room.TypeConverter
import org.json.JSONArray

class Converters {
    @TypeConverter
    fun fromStringArraylist(value: ArrayList<String>): String {
        return JSONArray(value).toString()
    }

    @TypeConverter
    fun toStringArrayList(value: String): ArrayList<String> {
        val target = ArrayList<String>()
        val jArray = JSONArray(value)
        for (i in 0 until jArray.length()) {
            target.add(jArray.getString(i))
        }
        return target
    }

    @TypeConverter
    fun fromIntArraylist(value: ArrayList<Int>): String {
        return JSONArray(value).toString()
    }

    @TypeConverter
    fun toIntArrayList(value: String): ArrayList<Int> {
        val target = ArrayList<Int>()
        val jArray = JSONArray(value)
        for (i in 0 until jArray.length()) {
            target.add(jArray.getInt(i))
        }
        return target
    }
}
