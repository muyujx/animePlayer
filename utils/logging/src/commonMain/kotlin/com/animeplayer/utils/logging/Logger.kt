package com.animeplayer.utils.logging

object Logger {
    fun debug(tag: String, message: String) {
        println("[DEBUG] [$tag] $message")
    }

    fun info(tag: String, message: String) {
        println("[INFO] [$tag] $message")
    }

    fun warn(tag: String, message: String) {
        println("[WARN] [$tag] $message")
    }

    fun error(tag: String, message: String, throwable: Throwable? = null) {
        println("[ERROR] [$tag] $message")
        throwable?.let { println(it) }
    }
}