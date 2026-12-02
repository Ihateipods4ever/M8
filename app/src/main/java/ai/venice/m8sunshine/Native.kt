package ai.venice.m8sunshine

object Native {
    init {
        System.loadLibrary("native-lib")
    }

    external fun nativeBlkSize(dev: String): Long
    external fun nativeBlkWrite(dev: String, off: Long, v: Int): Int
}
