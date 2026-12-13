package com.sudokustudio.core.sudoku

enum class GridSpec(
    val size: Int,
    val boxRows: Int,
    val boxCols: Int,
    val label: String,
    val shortLabel: String
) {
    GRID_4(4, 2, 2, "四宫格 4×4", "4×4"),
    GRID_6(6, 2, 3, "六宫格 6×6", "6×6"),
    GRID_9(9, 3, 3, "标准九宫 9×9", "9×9");

    val cellCount: Int = size * size
    val allDigitsMask: Int = ((1 shl size) - 1) shl 1 // bits 1..size

    val rowIndices: List<IntArray> = List(size) { r ->
        IntArray(size) { c -> r * size + c }
    }

    val colIndices: List<IntArray> = List(size) { c ->
        IntArray(size) { r -> r * size + c }
    }

    val boxIndices: List<IntArray> = List(size) { b ->
        val boxesPerRow = size / boxCols
        val br = (b / boxesPerRow) * boxRows
        val bc = (b % boxesPerRow) * boxCols
        IntArray(size) { i ->
            val r = br + i / boxCols
            val c = bc + i % boxCols
            r * size + c
        }
    }

    val peers: Array<IntArray> = Array(cellCount) { idx ->
        val r = idx / size
        val c = idx % size
        val b = boxOf(idx)
        val set = LinkedHashSet<Int>(size * 3)
        for (x in rowIndices[r]) if (x != idx) set.add(x)
        for (x in colIndices[c]) if (x != idx) set.add(x)
        for (x in boxIndices[b]) if (x != idx) set.add(x)
        set.toIntArray()
    }

    fun rowOf(idx: Int): Int = idx / size
    fun colOf(idx: Int): Int = idx % size
    fun boxOf(idx: Int): Int {
        val r = idx / size
        val c = idx % size
        val boxesPerRow = size / boxCols
        return (r / boxRows) * boxesPerRow + (c / boxCols)
    }

    fun coordLabel(idx: Int): String = "R${rowOf(idx) + 1}C${colOf(idx) + 1}"
}

enum class Difficulty(
    val title: String,
    val subtitle: String,
    val mistakeLimit: Int? // null = unlimited (beginner friendly)
) {
    BEGINNER("入门", "无错限练习 · 熟悉规则", null),
    EASY("简单", "基础排除法 · 轻松解压", 3),
    MEDIUM("中等", "区块摒除 · 逻辑进阶", 3),
    HARD("困难", "数对数组 · 深度推理", 3),
    EXPERT("专家", "高阶链式 · 极限烧脑", 3),
    MASTER("宗师", "超少线索 · 巅峰挑战", 3);

    fun clueTarget(spec: GridSpec): Int = when (spec) {
        GridSpec.GRID_4 -> when (this) {
            BEGINNER -> 11
            EASY -> 10
            MEDIUM -> 9
            HARD -> 8
            EXPERT -> 7
            MASTER -> 6
        }
        GridSpec.GRID_6 -> when (this) {
            BEGINNER -> 24
            EASY -> 21
            MEDIUM -> 18
            HARD -> 16
            EXPERT -> 14
            MASTER -> 12
        }
        GridSpec.GRID_9 -> when (this) {
            BEGINNER -> 52
            EASY -> 44
            MEDIUM -> 38
            HARD -> 32
            EXPERT -> 28
            MASTER -> 25
        }
    }
}
