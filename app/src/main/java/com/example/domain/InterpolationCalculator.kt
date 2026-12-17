package com.example.domain

import kotlin.math.abs

data class SingleInterpolationResult(
  val x1: Double,
  val x2: Double,
  val x: Double,
  val t1: Double,
  val t2: Double,
  val ratioX: Double,
  val answer: Double,
  val isExtrapolated: Boolean
)

data class DoubleInterpolationResult(
  val x1: Double,
  val x2: Double,
  val x: Double,
  val y1: Double,
  val y2: Double,
  val y: Double,
  val tv11: Double,
  val tv12: Double,
  val tv21: Double,
  val tv22: Double,
  val ratioX: Double,
  val ratioY: Double,
  val interpAtY1: Double,
  val interpAtY2: Double,
  val result: Double,
  val isExtrapolatedX: Boolean,
  val isExtrapolatedY: Boolean
) {
  val isExtrapolated: Boolean get() = isExtrapolatedX || isExtrapolatedY
}

object InterpolationCalculator {

  private const val EPS = 1e-12

  fun solveSingle(
    x1: Double,
    x2: Double,
    x: Double,
    t1: Double,
    t2: Double
  ): SingleInterpolationResult? {
    val spanX = x2 - x1
    if (abs(spanX) < EPS) return null
    val ratioX = (x - x1) / spanX
    val answer = t1 + ratioX * (t2 - t1)
    val minX = minOf(x1, x2)
    val maxX = maxOf(x1, x2)
    val isExtrapolated = x < minX - 1e-9 || x > maxX + 1e-9

    return SingleInterpolationResult(
      x1 = x1,
      x2 = x2,
      x = x,
      t1 = t1,
      t2 = t2,
      ratioX = ratioX,
      answer = answer,
      isExtrapolated = isExtrapolated
    )
  }

  fun solveDouble(
    x1: Double,
    x2: Double,
    x: Double,
    y1: Double,
    y2: Double,
    y: Double,
    tv11: Double,
    tv12: Double,
    tv21: Double,
    tv22: Double
  ): DoubleInterpolationResult? {
    val spanX = x2 - x1
    val spanY = y2 - y1
    if (abs(spanX) < EPS || abs(spanY) < EPS) return null

    val ratioX = (x - x1) / spanX
    val ratioY = (y - y1) / spanY

    val interpAtY1 = tv11 + ratioX * (tv12 - tv11)
    val interpAtY2 = tv21 + ratioX * (tv22 - tv21)
    val result = interpAtY1 + ratioY * (interpAtY2 - interpAtY1)

    val minX = minOf(x1, x2)
    val maxX = maxOf(x1, x2)
    val minY = minOf(y1, y2)
    val maxY = maxOf(y1, y2)

    return DoubleInterpolationResult(
      x1 = x1,
      x2 = x2,
      x = x,
      y1 = y1,
      y2 = y2,
      y = y,
      tv11 = tv11,
      tv12 = tv12,
      tv21 = tv21,
      tv22 = tv22,
      ratioX = ratioX,
      ratioY = ratioY,
      interpAtY1 = interpAtY1,
      interpAtY2 = interpAtY2,
      result = result,
      isExtrapolatedX = x < minX - 1e-9 || x > maxX + 1e-9,
      isExtrapolatedY = y < minY - 1e-9 || y > maxY + 1e-9
    )
  }
}
