package com.oni3xe.cybrkeyboard.ime

/**
 * Lines for an empty suggestion strip. Local and fixed. Nothing here is typed text.
 * [CHAR_MS] is the pause between characters. [HOLD_MS] is the pause after a line is complete.
 */
object IdleTicker {
    const val CHAR_MS = 72L
    const val HOLD_MS = 2400L

    /** Longest line that still fits the strip. Longer text ends in "..". */
    const val MAX_CHARS = 36

    val LINES: List<String> = listOf(
        "root@cybr:~$ ./listen --quiet",
        "firewall held. you may proceed.",
        "packet loss is a lifestyle.",
        "the cursor blinks. so do we.",
        "handshake complete. no witnesses.",
        "entropy low. coffee recommended.",
        "port 22 open. manners optional.",
        "checksum matched. trust nothing.",
        "while true; do sleep 1; done",
        "ping -c 1 the void",
        "git commit -m 'later'",
        "the ice is thin. skate anyway.",
        "traceroute ended in a shrug.",
        "cache warm. patience colder.",
        "fn main() { return ok; }",
        "latency is just suspense.",
        "tcp handshake. we shook.",
        "cat /dev/null > worries",
        "the log is quiet. suspicious.",
        "for i in 1..3; do blink; done",
        "signal lost. vibe intact.",
        "echo hello | wall -n",
        "subnet of one. still crowded.",
        "compile succeeded. somehow.",
    )

    /** Same ".." ending as a suggestion slot, if a line ever outgrows the strip. */
    fun fit(line: String): String {
        if (line.length <= MAX_CHARS) return line
        return line.take(MAX_CHARS - 2) + ".."
    }

    fun line(index: Int): String = LINES[Math.floorMod(index, LINES.size)]

    /** [steps] characters, or the whole line when motion is off. */
    fun reveal(line: String, steps: Int, reduceMotion: Boolean): String {
        if (reduceMotion) return line
        if (steps <= 0) return ""
        if (steps >= line.length) return line
        return line.take(steps)
    }
}
