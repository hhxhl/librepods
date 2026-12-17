/*
 * LibrePods - AirPods liberated from Apple's ecosystem
 * Copyright (C) 2026 LibrePods contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 or later.
 */
package me.kavishdevar.librepods.bluetooth

/** Shared interpretation of the public proximity advertisement's lid fields. */
internal class AirPodsLidState private constructor(
    val state: State,
    val closedFlagSet: Boolean
) {
    enum class State { OPEN, CLOSED, UNKNOWN }

    val isKnown: Boolean
        get() = state != State.UNKNOWN

    // Preserve reconnect discovery when the lid is unknown, but always reject
    // an explicit closed flag, including broadcasts from a bud outside the case.
    val allowsAutoConnect: Boolean
        get() = !closedFlagSet

    companion object {
        const val LID_BYTE_INDEX = 8
        const val CLOSED_FLAG_MASK = 0x08

        fun parse(data: ByteArray): AirPodsLidState {
            require(data.size > LID_BYTE_INDEX) { "Missing AirPods lid fields" }
            val lid = data[LID_BYTE_INDEX].toInt() and 0xff
            val thisInCase = (data[5].toInt() and 0x40) != 0
            val closedFlagSet = (lid and CLOSED_FLAG_MASK) != 0
            val state = when {
                lid == 0 || !thisInCase -> State.UNKNOWN
                closedFlagSet -> State.CLOSED
                else -> State.OPEN
            }
            return AirPodsLidState(state, closedFlagSet)
        }
    }
}
