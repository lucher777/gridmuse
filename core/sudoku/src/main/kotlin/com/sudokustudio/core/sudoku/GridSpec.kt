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
            BEGINNER -> 9
            EASY -> 7
            MEDIUM -> 6
            HARD, EXPERT, MASTER -> 5
        }
        GridSpec.GRID_6 -> when (this) {
            BEGINNER -> 20
            EASY -> 17
            MEDIUM -> 14
            HARD -> 12
            EXPERT, MASTER -> 10
        }
        GridSpec.GRID_9 -> when (this) {
            BEGINNER -> 46
            EASY -> 38
            MEDIUM -> 32
            HARD -> 27
            EXPERT -> 24
            MASTER -> 21
        }
    }
}
