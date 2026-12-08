package com.yourfriendy.analyser.data

import android.content.Context
import android.provider.CallLog

object CallLogRepository {
    /** Reads the whole call log on-device. Needs READ_CALL_LOG. */
    fun load(context: Context): List<CallEntry> {
        val out = ArrayList<CallEntry>()
        val projection = arrayOf(
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
        )
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI, projection, null, null, CallLog.Calls.DATE + " DESC"
        )?.use { c ->
            val iNum = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val iName = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val iType = c.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val iDate = c.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val iDur = c.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            while (c.moveToNext()) {
                out.add(
                    CallEntry(
                        number = c.getString(iNum) ?: "",
                        name = c.getString(iName),
                        type = c.getInt(iType),
                        date = c.getLong(iDate),
                        duration = c.getLong(iDur),
                    )
                )
            }
        }
        return out
    }
}
