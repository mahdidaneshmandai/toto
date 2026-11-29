package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

// اجرای ایمن و محدودشده کارهای پس‌زمینه در BroadcastReceiver با goAsync() و مهلت ۸.۵ ثانیه‌ای ANR-safe
@OptIn(ExperimentalCoroutinesApi::class)
object ReceiverAsyncRunner {
    private const val TAG = "ReceiverAsyncRunner"
    const val DEFAULT_TIMEOUT_MS = 8_500L

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught coroutine failure inside BroadcastReceiver", throwable)
    }

    // یک Scope مشترک با محدودیت همزمانی برای جلوگیری از ایجاد Thread/Scope بی‌رویه در برودکست‌ها
    private val sharedScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO.limitedParallelism(2) + exceptionHandler
    )

    fun run(
        receiver: BroadcastReceiver,
        context: Context,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
        block: suspend (Context) -> Unit
    ) {
        val pendingResult = receiver.goAsync()
        val appContext = context.applicationContext
        sharedScope.launch {
            try {
                withTimeout(timeoutMs) {
                    block(appContext)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "BroadcastReceiver work timed out after ${timeoutMs}ms", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "BroadcastReceiver work failed", e)
            } finally {
                try {
                    pendingResult?.finish()
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "PendingResult already finished", e)
                }
            }
        }
    }
}
