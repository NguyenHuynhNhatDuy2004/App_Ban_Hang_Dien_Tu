package com.example.appbanhangdientu.data

import android.content.Context
import com.example.appbanhangdientu.model.OrderNotification

object NotificationReadStore {

    private const val PREF_NAME =
        "techstore_notification_reads"

    private fun getPreferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

    private fun getKey(
        uid: String,
        orderId: String
    ): String {

        return "${uid}_${orderId}"
    }

    fun isRead(
        context: Context,
        notification: OrderNotification
    ): Boolean {

        val uid =
            FirebaseManager.currentUserId ?: return false

        val savedStatus =
            getPreferences(context).getString(
                getKey(uid, notification.orderId),
                null
            )

        return savedStatus == notification.status
    }

    fun markAsRead(
        context: Context,
        notification: OrderNotification
    ) {

        val uid =
            FirebaseManager.currentUserId ?: return

        getPreferences(context)
            .edit()
            .putString(
                getKey(uid, notification.orderId),
                notification.status
            )
            .apply()
    }

    fun markAllAsRead(
        context: Context,
        notifications: List<OrderNotification>
    ) {

        val uid =
            FirebaseManager.currentUserId ?: return

        val editor =
            getPreferences(context).edit()

        notifications.forEach { notification ->

            editor.putString(
                getKey(uid, notification.orderId),
                notification.status
            )
        }

        editor.apply()
    }

    fun countUnread(
        context: Context,
        notifications: List<OrderNotification>
    ): Int {

        return notifications.count {
            !isRead(context, it)
        }
    }
}