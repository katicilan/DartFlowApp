package com.example.myapplication

object CheckoutGuide {

    private data class Target(val label: String, val value: Int, val isDouble: Boolean, val isTriple: Boolean)

    private val doubleOuts: Map<Int, String> = mapOf(
        170 to "T20 • T20 • D25", 167 to "T20 • T19 • D25", 164 to "T20 • T18 • D25",
        161 to "T20 • T17 • D25", 160 to "T20 • T20 • D20", 158 to "T20 • T20 • D19",
        157 to "T20 • T19 • D20", 156 to "T20 • T20 • D18", 155 to "T20 • T19 • D19",
        154 to "T20 • T18 • D20", 153 to "T20 • T19 • D18", 152 to "T20 • T20 • D16",
        151 to "T20 • T17 • D20", 150 to "T20 • T18 • D18", 149 to "T20 • T19 • D16",
        148 to "T20 • T16 • D20", 147 to "T20 • T17 • D18", 146 to "T20 • T18 • D16",
        145 to "T20 • T15 • D20", 144 to "T20 • T20 • D12", 143 to "T20 • T17 • D16",
        142 to "T20 • T14 • D20", 141 to "T20 • T19 • D12", 140 to "T20 • T20 • D10",
        139 to "T19 • T14 • D20", 138 to "T20 • T18 • D12", 137 to "T20 • T19 • D10",
        136 to "T20 • T20 • D8", 135 to "T20 • T17 • D12", 134 to "T20 • T14 • D16",
        133 to "T20 • T19 • D8", 132 to "T20 • T16 • D12", 131 to "T20 • T13 • D16",
        130 to "T20 • T20 • D5", 129 to "T19 • T16 • D12", 128 to "T18 • T14 • D16",
        127 to "T20 • T17 • D8", 126 to "T19 • T19 • D6", 125 to "25 • T20 • D20",
        124 to "T20 • T16 • D8", 123 to "T19 • T16 • D9", 122 to "T18 • T20 • D4",
        121 to "T20 • T11 • D14", 120 to "T20 • 20 • D20", 119 to "T19 • T12 • D13",
        118 to "T20 • 18 • D20", 117 to "T20 • 17 • D20", 116 to "T20 • 16 • D20",
        115 to "T20 • 15 • D20", 114 to "T20 • 14 • D20", 113 to "T20 • 13 • D20",
        112 to "T20 • 12 • D20", 111 to "T20 • 19 • D16", 110 to "T20 • 18 • D16",
        109 to "T20 • 17 • D16", 108 to "T20 • 16 • D16", 107 to "T19 • 18 • D16",
        106 to "T20 • 14 • D16", 105 to "T20 • 13 • D16", 104 to "T18 • 18 • D16",
        103 to "T20 • 11 • D16", 102 to "T20 • 10 • D16", 101 to "T20 • 9 • D16",
        100 to "T20 • D20", 99 to "T19 • 10 • D16", 98 to "T20 • D19", 97 to "T19 • D20",
        96 to "T20 • D18", 95 to "T19 • D19", 94 to "T18 • D20", 93 to "T19 • D18",
        92 to "T20 • D16", 91 to "T17 • D20", 90 to "T20 • D15", 89 to "T19 • D16",
        88 to "T16 • D20", 87 to "T17 • D18", 86 to "T18 • D16", 85 to "T15 • D20",
        84 to "T20 • D12", 83 to "T17 • D16", 82 to "T14 • D20", 81 to "T19 • D12",
        80 to "T20 • D10", 79 to "T13 • D20", 78 to "T18 • D12", 77 to "T19 • D10",
        76 to "T20 • D8", 75 to "T17 • D12", 74 to "T14 • D16", 73 to "T19 • D8",
        72 to "T16 • D12", 71 to "T13 • D16", 70 to "T18 • D8", 69 to "T19 • D6",
        68 to "T20 • D4", 67 to "T17 • D8", 66 to "T10 • D18", 65 to "25 • D20",
        64 to "T16 • D8", 63 to "T13 • D12", 62 to "T10 • D16", 61 to "25 • D18",
        60 to "20 • D20", 59 to "19 • D20", 58 to "18 • D20", 57 to "17 • D20",
        56 to "16 • D20", 55 to "15 • D20", 54 to "14 • D20", 53 to "13 • D20",
        52 to "20 • D16", 51 to "19 • D16", 50 to "18 • D16", 49 to "17 • D16",
        48 to "16 • D16", 47 to "15 • D16", 46 to "14 • D16", 45 to "13 • D16",
        44 to "12 • D16", 43 to "11 • D16", 42 to "10 • D16", 41 to "9 • D16",
        40 to "D20", 38 to "D19", 36 to "D18", 34 to "D17", 32 to "D16", 30 to "D15",
        28 to "D14", 26 to "D13", 24 to "D12", 22 to "D11", 20 to "D10", 18 to "D9",
        16 to "D8", 14 to "D7", 12 to "D6", 10 to "D5", 8 to "D4", 6 to "D3", 4 to "D2", 2 to "D1"
    )

    private val allTargets: List<Target> by lazy {
        val list = mutableListOf<Target>()
        for (i in 20 downTo 1) {
            list.add(Target("T$i", i * 3, isDouble = false, isTriple = true))
            list.add(Target("D$i", i * 2, isDouble = true, isTriple = false))
            list.add(Target("$i", i, isDouble = false, isTriple = false))
        }
        list.add(Target("D25", 50, isDouble = true, isTriple = false))
        list.add(Target("BULL", 25, isDouble = false, isTriple = false))
        list.sortedByDescending { it.value }
    }

    fun getCheckoutHint(score: Int, outMode: OutMode): String? {
        if (score > 170 || score < 1) return null
        if (outMode != OutMode.SINGLE_OUT && score < 2) return null

        if (outMode == OutMode.DOUBLE_OUT) {
            return doubleOuts[score]
        }

        val validFinishes = allTargets.filter { target ->
            when (outMode) {
                OutMode.SINGLE_OUT -> true
                OutMode.DOUBLE_OUT -> target.isDouble
                OutMode.MASTER_OUT -> target.isDouble || target.isTriple
            }
        }

        // 1 strelica
        validFinishes.firstOrNull { it.value == score }?.let { return it.label }

        // 2 strelice
        for (first in allTargets) {
            val rem = score - first.value
            if (rem > 0) {
                validFinishes.firstOrNull { it.value == rem }?.let {
                    return "${first.label} • ${it.label}"
                }
            }
        }

        // 3 strelice
        for (first in allTargets) {
            for (second in allTargets) {
                val rem = score - first.value - second.value
                if (rem > 0) {
                    validFinishes.firstOrNull { it.value == rem }?.let {
                        return "${first.label} • ${second.label} • ${it.label}"
                    }
                }
            }
        }
        return null
    }
}
