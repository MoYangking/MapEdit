package com.mapeditor.core.interfaces.event

/**
 * 事件处理器接口
 */
interface IEventHandler<T> {
    /**
     * 处理事件
     */
    fun handle(event: T)
}

/**
 * 事件总线接口
 */
interface IEventBus {
    /**
     * 注册事件处理器
     */
    fun <T> register(eventType: Class<T>, handler: IEventHandler<T>)

    /**
     * 注销事件处理器
     */
    fun <T> unregister(eventType: Class<T>, handler: IEventHandler<T>)

    /**
     * 发布事件
     */
    fun <T> fire(event: T)
}

