package com.awd.wristroute

import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.parser.ManeuverIconClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

class ManeuverIconClassifierTest {

    private fun parseGrid(rows: List<String>): Array<BooleanArray> {
        val h = rows.size
        val w = rows.first().length
        return Array(h) { y ->
            BooleanArray(w) { x -> rows[y][x] == '#' }
        }
    }

    @Test
    fun detectsLeftTurnArrow() {
        val grid = parseGrid(
            listOf(
                "................",
                "....#...........",
                "...##...........",
                "..############..",
                "...##........#..",
                "....#........#..",
                ".............#..",
                ".............#..",
                ".............#..",
                ".............#..",
                ".............#..",
                ".............#..",
                ".............#..",
                ".............#..",
                "................",
                "................"
            )
        )
        assertEquals(TurnDirection.LEFT, ManeuverIconClassifier.classifyGrid(grid))
    }

    @Test
    fun detectsRightTurnArrow() {
        val grid = parseGrid(
            listOf(
                "................",
                "...........#....",
                "...........##...",
                "..############..",
                "..#........##...",
                "..#........#....",
                "..#.............",
                "..#.............",
                "..#.............",
                "..#.............",
                "..#.............",
                "..#.............",
                "..#.............",
                "..#.............",
                "................",
                "................"
            )
        )
        assertEquals(TurnDirection.RIGHT, ManeuverIconClassifier.classifyGrid(grid))
    }

    @Test
    fun detectsStraightUpArrow() {
        val grid = parseGrid(
            listOf(
                "................",
                ".......##.......",
                "......####......",
                ".....######.....",
                "....########....",
                "...##########...",
                ".......##.......",
                ".......##.......",
                ".......##.......",
                ".......##.......",
                ".......##.......",
                ".......##.......",
                ".......##.......",
                ".......##.......",
                "................",
                "................"
            )
        )
        assertEquals(TurnDirection.STRAIGHT, ManeuverIconClassifier.classifyGrid(grid))
    }

    @Test
    fun detectsRoundaboutRing() {
        val grid = parseGrid(
            listOf(
                "................",
                ".....######.....",
                "...##......##...",
                "..#..........#..",
                "..#..........#..",
                ".#............#.",
                ".#............#.",
                ".#............#.",
                ".#............#.",
                "..#..........#..",
                "..#..........#..",
                "...##......##...",
                ".....######.....",
                "................",
                "................",
                "................"
            )
        )
        assertEquals(TurnDirection.ROUNDABOUT, ManeuverIconClassifier.classifyGrid(grid))
    }
}
