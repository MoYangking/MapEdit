package com.mapeditor.event

import kotlinx.coroutines.*
import java.util.ArrayList
import java.util.Collections
import kotlin.coroutines.CoroutineContext

/**
 * 事件总线接口
 */
interface IEventBus {
    /**
     * 注册事件监听器
     */
    fun <T : Any> on(type: Class<T>, listener: EventListener<T>, priority: Int = 0)

    /**
     * 移除事件监听器
     */
    fun <T : Any> remove(type: Class<T>, listener: EventListener<T>): Boolean

    /**
     * 触发事件
     */
    fun <T : Any> fire(event: T)

    /**
     * 取消事件传播
     */
    fun <T : Any> cancel(event: T)

    /**
     * 检查事件是否被取消
     */
    fun <T : Any> isCancelled(event: T): Boolean

    /**
     * 异步触发事件
     */
    suspend fun <T : Any> fireAsync(event: T, context: CoroutineContext = Dispatchers.Default)

    /**
     * 清除所有事件监听器
     */
    fun clear()
}

/**
 * 事件监听器接口
 */
fun interface EventListener<T> {
    /**
     * 处理事件
     */
    fun handle(event: T)
}

/**
 * 事件总线实现
 */
object Events : IEventBus {
    /**
     * 包装类，用于保存监听器及其关联的优先级
     */
    private data class ListenerWrapper<T>(val listener: EventListener<T>, val priority: Int)

    // 存储事件监听器的映射
    private val events = mutableMapOf<Any, MutableList<ListenerWrapper<*>>>()

    // 跟踪被取消事件的映射
    private val cancelledEvents = mutableMapOf<Any, Boolean>()

    // 默认优先级
    const val DEFAULT_PRIORITY = 0

    /**
     * 注册事件监听器
     */
    override fun <T : Any> on(type: Class<T>, listener: EventListener<T>, priority: Int) {
        val wrapper = ListenerWrapper(listener, priority)
        val listeners = events.getOrPut(type) { mutableListOf() } as MutableList<ListenerWrapper<T>>

        // 插入监听器并保持优先级顺序（高优先级在前）
        val comparator = compareByDescending<ListenerWrapper<*>> { it.priority }
        val index = Collections.binarySearch(listeners, wrapper, comparator)
        val insertIndex = if (index < 0) -index - 1 else index
        listeners.add(insertIndex, wrapper)
    }

    /**
     * 注册事件监听器（内联泛型版本）
     */
    inline fun <reified T : Any> on(listener: EventListener<T>, priority: Int = DEFAULT_PRIORITY) {
        on(T::class.java, listener, priority)
    }

    /**
     * 注册事件监听器（Lambda版本）
     */
    inline fun <reified T : Any> on(priority: Int = DEFAULT_PRIORITY, noinline handler: (T) -> Unit) {
        on(T::class.java, EventListener { event -> handler(event) }, priority)
    }

    /**
     * 处理枚举触发的事件
     */
    fun run(type: Any, listener: Runnable, priority: Int = DEFAULT_PRIORITY) {
        val eventListener = EventListener<Any> { _ -> listener.run() }
        val wrapper = ListenerWrapper(eventListener, priority)
        val listeners = events.getOrPut(type) { mutableListOf() } as MutableList<ListenerWrapper<Any>>

        // 插入监听器并保持优先级顺序
        val comparator = compareByDescending<ListenerWrapper<*>> { it.priority }
        val index = Collections.binarySearch(listeners, wrapper, comparator)
        val insertIndex = if (index < 0) -index - 1 else index
        listeners.add(insertIndex, wrapper)
    }

    /**
     * 移除事件监听器
     */
    override fun <T : Any> remove(type: Class<T>, listener: EventListener<T>): Boolean {
        val listeners = events[type] ?: return false
        return listeners.removeIf { wrapper ->
            wrapper.listener == listener
        }
    }

    /**
     * 移除事件监听器（内联泛型版本）
     */
    inline fun <reified T : Any> remove(listener: EventListener<T>): Boolean {
        return remove(T::class.java, listener)
    }

    /**
     * 取消事件，阻止后续监听器被调用
     */
    override fun <T : Any> cancel(event: T) {
        cancelledEvents[event] = true
    }

    /**
     * 检查事件是否已被取消
     */
    override fun <T : Any> isCancelled(event: T): Boolean {
        return cancelledEvents[event] == true
    }

    /**
     * 触发枚举事件，按优先级顺序调用监听器
     */
    fun <T : Enum<T>> fire(type: T) {
        val listeners = events[type.javaClass] ?: return

        // 重置取消状态
        cancelledEvents.remove(type)

        // 创建副本以防止并发修改异常
        for (wrapper in ArrayList(listeners)) {
            // 如果事件已被取消，停止传播
            if (isCancelled(type)) break

            @Suppress("UNCHECKED_CAST")
            (wrapper as ListenerWrapper<T>).listener.handle(type)
        }

        // 清理取消状态
        cancelledEvents.remove(type)
    }

    /**
     * 触发事件，按优先级顺序调用监听器
     */
    override fun <T : Any> fire(event: T) {
        fire(event.javaClass, event)
    }

    /**
     * 内部方法：按类型触发事件
     */
    private fun <T : Any> fire(ctype: Class<*>, event: T) {
        val listeners = events[ctype] ?: return

        // 重置取消状态
        cancelledEvents.remove(event)

        // 创建副本以防止并发修改异常
        for (wrapper in ArrayList(listeners)) {
            // 如果事件已被取消，停止传播
            if (isCancelled(event)) break

            @Suppress("UNCHECKED_CAST")
            (wrapper as ListenerWrapper<T>).listener.handle(event)
        }

        // 清理取消状态
        cancelledEvents.remove(event)
    }

    /**
     * 异步触发事件，返回一个等待所有监听器完成的任务
     */
    override suspend fun <T : Any> fireAsync(event: T, context: CoroutineContext) = coroutineScope {
        val ctype = event.javaClass
        val listeners = events[ctype] ?: return@coroutineScope

        // 重置取消状态
        cancelledEvents.remove(event)

        // 创建副本以防止并发修改异常
        val listenersCopy = ArrayList(listeners)

        // 使用协程并行处理所有未取消的监听器
        val jobs = mutableListOf<Job>()

        for (wrapper in listenersCopy) {
            // 如果事件已被取消，停止传播
            if (isCancelled(event)) break

            val job = launch(context) {
                @Suppress("UNCHECKED_CAST")
                (wrapper as ListenerWrapper<T>).listener.handle(event)
            }
            jobs.add(job)
        }

        // 等待所有任务完成
        jobs.forEach { it.join() }

        // 清理取消状态
        cancelledEvents.remove(event)
    }

    /**
     * 异步触发事件（阻塞版本）
     */
    inline fun <reified T : Any> fireAsyncBlocking(
        event: T,
        context: CoroutineContext = Dispatchers.Default
    ) = runBlocking {
        fireAsync(event, context)
    }

    /**
     * 清除所有注册的事件和监听器
     */
    override fun clear() {
        events.clear()
        cancelledEvents.clear()
    }
}