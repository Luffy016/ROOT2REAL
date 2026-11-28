package io.github.luffy016.roottoreal

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.room.Room
import io.github.luffy016.roottoreal.data.Repo
import io.github.luffy016.roottoreal.data.RtrDb

class RtrApp : Application() {
    // One database per process: the app, alarm receivers and the widget share it.
    // shortcut: no migrations exist yet; schema v1 is the first release. Never add destructive fallback (REL-03).
    val repo by lazy { Repo(this, Room.databaseBuilder(this, RtrDb::class.java, "rtr.db").build()) }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(Reminders.CHANNEL, "Daily mission", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }
}
