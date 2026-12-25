package br.com.novais.controletv

/** Protocolo Samsung32: endereço, endereço, comando, ~comando; bit menos significativo primeiro. */
object Samsung32 {
    const val CARRIER_HZ = 38_000
    const val ADDRESS = 0x07

    const val POWER = 0x02
    const val POWER_ALT = 0xE6
    const val MUTE = 0x0F
    const val VOL_UP = 0x07
    const val VOL_DOWN = 0x0B
    const val CH_UP = 0x12
    const val CH_DOWN = 0x10
    const val UP = 0x60
    const val DOWN = 0x61
    const val LEFT = 0x65
    const val RIGHT = 0x62
    const val OK = 0x68
    const val BACK = 0x58
    const val HOME = 0x79
    const val PLAY_PAUSE = 0xB9
    const val SOURCE = 0x01
    const val RED = 0x6C
    const val GREEN = 0x14
    const val YELLOW = 0x15
    const val BLUE = 0x16
    const val NETFLIX = 0xF3
    const val PRIME = 0xF4

    /** Índice = dígito. */
    val DIGITS = intArrayOf(0x11, 0x04, 0x05, 0x06, 0x08, 0x09, 0x0A, 0x0C, 0x0D, 0x0E)

    private const val HEADER = 4500
    private const val MARK = 560
    private const val SPACE_0 = 560
    private const val SPACE_1 = 1690
    private const val GAP = 45_000

    /** Durações alternadas (ligado, desligado) em microssegundos. */
    fun frame(command: Int): IntArray {
        require(command in 0..0xFF)
        val bytes = intArrayOf(ADDRESS, ADDRESS, command, command xor 0xFF)
        val out = ArrayList<Int>(68)
        out += HEADER
        out += HEADER
        for (byte in bytes) for (bit in 0 until 8) {
            out += MARK
            out += if ((byte shr bit) and 1 == 1) SPACE_1 else SPACE_0
        }
        out += MARK
        out += GAP
        return out.toIntArray()
    }
}
