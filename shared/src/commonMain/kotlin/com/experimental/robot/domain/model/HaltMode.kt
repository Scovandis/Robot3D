package com.experimental.robot.domain.model

enum class HaltMode {
    RUNNING,

    STOP,

    EMERGENCY_STOP,

    SAFETY_LOCK;

    val isLatched: Boolean get() = this == EMERGENCY_STOP || this == SAFETY_LOCK

    val blocksMovement: Boolean get() = this != RUNNING
}

enum class StopReason(val label: String) {
    NONE(label = "-"),
    NO_HAND(label = "Tidak ada tangan"),
    HAND_LOST(label = "Tangan hilang dari frame"),
    LOW_CONFIDENCE(label = "Keyakinan gestur terlalu rendah"),
    LOW_FRAME_RATE(label = "Laju deteksi terlalu rendah"),
    OBSTACLE(label = "Ada penghalang di depan"),
    BATTERY(label = "Baterai robot kritis"),
    LINK_LOST(label = "Koneksi ke robot hilang"),
    COMMAND_TIMEOUT(label = "Robot tidak merespons"),
    EMERGENCY(label = "Emergency stop"),
    INTERNAL_ERROR(label = "Kesalahan internal — tekan Reset"),
}
