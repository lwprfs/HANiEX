package com.yenaly.han1meviewer.base

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.startup.Initializer
import com.yenaly.han1meviewer.util.ActivityManager
import com.yenaly.han1meviewer.util.ScreenSecurity
import com.yenaly.han1meviewer.util.applicationContext as globalApplicationContext
import java.lang.ref.WeakReference

open class BaseApplication : Application(), Application.ActivityLifecycleCallbacks {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // 全局 Context 兜底：崩溃收集页运行在独立进程，androidx.startup 可能尚未执行，
        // 此时 Preferences / ScreenSecurity 取不到 Context 会让崩溃页自己先崩溃
        globalApplicationContext = this
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        // 崩溃页所在进程可能没有完成设置初始化，防窥屏失败不应连累崩溃页
        runCatching { ScreenSecurity.apply(activity) }
    }

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityResumed(activity: Activity) {
        ActivityManager.currentActivity = WeakReference(activity)
        runCatching { ScreenSecurity.apply(activity) }
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

open class BaseInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        globalApplicationContext = context
    }

    override fun dependencies(): MutableList<Class<out Initializer<*>>> = mutableListOf()
}
