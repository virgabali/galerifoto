package com.example.editor

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.max
import kotlin.math.min

/**
 * Shared bounded daemon worker pool for multi-core CPU image processing.
 *
 * Photo editing kernels (tone/LUT, skin protection, denoise, sharpen, clarity,
 * Ultra HDR tiled fallback, Super Pixel tiled fallback) are embarrassingly parallel
 * across rows and tiles. Running them across available CPU cores with zero coroutine
 * dispatch overhead delivers ~3×–6× speedups on modern multi-core SoCs without
 * spawning unbounded threads or risking OOM.
 */
object ParallelPixels {

    private val cpuCount: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
    private val threadIndex = AtomicInteger(1)

    private val executor = Executors.newFixedThreadPool(
        cpuCount,
        ThreadFactory { runnable ->
            Thread(runnable, "gallery-px-${threadIndex.getAndIncrement()}").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY
            }
        },
    )

    val workerCount: Int
        get() = cpuCount

    /**
     * Splits `[startY, endY)` across up to [cpuCount] worker threads.
     * Falls back inline on the calling thread for tiny slices to avoid scheduling overhead.
     */
    fun parallelRange(
        startY: Int,
        endY: Int,
        minRowsPerTask: Int = 24,
        block: (chunkStart: Int, chunkEnd: Int) -> Unit,
    ) {
        val total = endY - startY
        if (total <= 0) return
        val maxTasks = min(cpuCount, max(1, total / minRowsPerTask))
        if (maxTasks <= 1) {
            block(startY, endY)
            return
        }

        val chunkSize = (total + maxTasks - 1) / maxTasks
        val actualTasks = (total + chunkSize - 1) / chunkSize
        val latch = CountDownLatch(actualTasks - 1)
        val firstError = AtomicReference<Throwable?>(null)

        var taskIdx = 1
        while (taskIdx < actualTasks) {
            val s = startY + taskIdx * chunkSize
            val e = min(endY, s + chunkSize)
            executor.execute {
                try {
                    if (s < e) block(s, e)
                } catch (t: Throwable) {
                    firstError.compareAndSet(null, t)
                } finally {
                    latch.countDown()
                }
            }
            taskIdx++
        }

        // Calling thread executes chunk 0 so we don't waste a core idling on await()
        try {
            val s0 = startY
            val e0 = min(endY, startY + chunkSize)
            if (s0 < e0) block(s0, e0)
        } catch (t: Throwable) {
            firstError.compareAndSet(null, t)
        } finally {
            latch.await()
        }

        firstError.get()?.let { throw it }
    }

    /**
     * Runs [taskCount] independent jobs in parallel across the shared pool.
     * Calling thread executes index 0 directly.
     */
    fun parallelTasks(
        taskCount: Int,
        block: (index: Int) -> Unit,
    ) {
        if (taskCount <= 0) return
        if (taskCount == 1 || cpuCount <= 1) {
            for (i in 0 until taskCount) block(i)
            return
        }
        val workers = min(cpuCount, taskCount)
        val nextIndex = AtomicInteger(1)
        val latch = CountDownLatch(workers - 1)
        val firstError = AtomicReference<Throwable?>(null)

        for (w in 1 until workers) {
            executor.execute {
                try {
                    while (true) {
                        val idx = nextIndex.getAndIncrement()
                        if (idx >= taskCount) break
                        block(idx)
                    }
                } catch (t: Throwable) {
                    firstError.compareAndSet(null, t)
                } finally {
                    latch.countDown()
                }
            }
        }

        try {
            block(0)
            while (true) {
                val idx = nextIndex.getAndIncrement()
                if (idx >= taskCount) break
                block(idx)
            }
        } catch (t: Throwable) {
            firstError.compareAndSet(null, t)
        } finally {
            latch.await()
        }

        firstError.get()?.let { throw it }
    }
}
