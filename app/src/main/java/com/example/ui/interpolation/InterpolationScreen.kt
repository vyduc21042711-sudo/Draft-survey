package com.example.ui.interpolation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.clearOnFocus
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DoubleInterpolationResult
import com.example.domain.InterpolationCalculator
import com.example.domain.SingleInterpolationResult
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.str
import com.example.ui.i18n.tr
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

private val InterpCanvasBg = Color(0xFF0A1422)
private val InterpCardBg = Color(0xFF101E32)
private val InterpCardBorder = Color(0xFF213754)
private val InterpTrackBg = Color(0xFF0D1D31)
private val InterpActiveBlue = Color(0xFF22B8F8)
private val InterpActiveText = Color(0xFF061627)
private val InterpMutedText = Color(0xFFA0B3C9)
private val InterpAmber = Color(0xFFE09132)
private val InterpYellowCell = Color(0xFFFDF84A)
private val InterpCreamCell = Color(0xFFFEFDE0)
private val InterpCreamBorder = Color(0xFFDAD59C)
private val InterpCellInk = Color(0xFF0F172A)
private val InterpCellPlaceholder = Color(0xFF64748B)
private val InterpAnswerBg = Color(0xFF133135)
private val InterpAnswerBorder = Color(0xFF2D7D5B)
private val InterpAnswerAccent = Color(0xFF34D399)
private val InterpInlineBoxBg = Color(0xFF0B1729)
private val InterpClearRed = Color(0xFFF87171)

private val DecimalRegex = Regex("^-?\\d*(\\.\\d*)?$")

@Composable
fun InterpolationScreen(
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val lang = LocalAppLanguage.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Single, 1 = Double
  var showHelpDialog by remember { mutableStateOf(false) }

  // Single interpolation inputs
  var sX1 by remember { mutableStateOf("") }
  var sT1 by remember { mutableStateOf("") }
  var sX by remember { mutableStateOf("") }
  var sX2 by remember { mutableStateOf("") }
  var sT2 by remember { mutableStateOf("") }

  // Double interpolation inputs
  var dX1 by remember { mutableStateOf("") }
  var dX by remember { mutableStateOf("") }
  var dX2 by remember { mutableStateOf("") }
  var dY1 by remember { mutableStateOf("") }
  var dY by remember { mutableStateOf("") }
  var dY2 by remember { mutableStateOf("") }
  var dTv11 by remember { mutableStateOf("") }
  var dTv12 by remember { mutableStateOf("") }
  var dTv21 by remember { mutableStateOf("") }
  var dTv22 by remember { mutableStateOf("") }

  // Parse Single
  val sX1Num = parseDoubleOrNull(sX1)
  val sT1Num = parseDoubleOrNull(sT1)
  val sXNum = parseDoubleOrNull(sX)
  val sX2Num = parseDoubleOrNull(sX2)
  val sT2Num = parseDoubleOrNull(sT2)
  val singleAllProvided =
    sX1Num != null && sT1Num != null && sXNum != null && sX2Num != null && sT2Num != null
  val singleZeroSpan = singleAllProvided && abs((sX2Num ?: 0.0) - (sX1Num ?: 0.0)) < 1e-12
  val singleResult: SingleInterpolationResult? = if (singleAllProvided && !singleZeroSpan) {
    InterpolationCalculator.solveSingle(
      x1 = sX1Num!!,
      x2 = sX2Num!!,
      x = sXNum!!,
      t1 = sT1Num!!,
      t2 = sT2Num!!
    )
  } else {
    null
  }

  // Parse Double
  val dX1Num = parseDoubleOrNull(dX1)
  val dXNum = parseDoubleOrNull(dX)
  val dX2Num = parseDoubleOrNull(dX2)
  val dY1Num = parseDoubleOrNull(dY1)
  val dYNum = parseDoubleOrNull(dY)
  val dY2Num = parseDoubleOrNull(dY2)
  val dTv11Num = parseDoubleOrNull(dTv11)
  val dTv12Num = parseDoubleOrNull(dTv12)
  val dTv21Num = parseDoubleOrNull(dTv21)
  val dTv22Num = parseDoubleOrNull(dTv22)

  val doubleAllProvided = dX1Num != null && dXNum != null && dX2Num != null &&
    dY1Num != null && dYNum != null && dY2Num != null &&
    dTv11Num != null && dTv12Num != null && dTv21Num != null && dTv22Num != null
  val doubleZeroSpanX = doubleAllProvided && abs((dX2Num ?: 0.0) - (dX1Num ?: 0.0)) < 1e-12
  val doubleZeroSpanY = doubleAllProvided && abs((dY2Num ?: 0.0) - (dY1Num ?: 0.0)) < 1e-12
  val doubleResult: DoubleInterpolationResult? =
    if (doubleAllProvided && !doubleZeroSpanX && !doubleZeroSpanY) {
      InterpolationCalculator.solveDouble(
        x1 = dX1Num!!,
        x2 = dX2Num!!,
        x = dXNum!!,
        y1 = dY1Num!!,
        y2 = dY2Num!!,
        y = dYNum!!,
        tv11 = dTv11Num!!,
        tv12 = dTv12Num!!,
        tv21 = dTv21Num!!,
        tv22 = dTv22Num!!
      )
    } else {
      null
    }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(InterpCanvasBg),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 640.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Top Utility Bar (Subtitle + Sample + Help + Clear)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = tr(
            "Tìm giá trị giữa các mốc bảng",
            "Solve between known table points"
          ),
          style = MaterialTheme.typography.bodySmall,
          color = InterpMutedText,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp)
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = {
              if (selectedTab == 0) {
                sX1 = "8.40"
                sT1 = "21450"
                sX = "8.46"
                sX2 = "8.50"
                sT2 = "21790"
              } else {
                dX1 = "8.0"
                dX = "8.3"
                dX2 = "9.0"
                dY1 = "-1.0"
                dY = "-0.4"
                dY2 = "0.0"
                dTv11 = "18240"
                dTv12 = "21180"
                dTv21 = "18520"
                dTv22 = "21500"
              }
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, InterpCardBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 40.dp)
              .testTag("interp_sample_button")
          ) {
            Icon(
              imageVector = Icons.Filled.AutoFixHigh,
              contentDescription = null,
              tint = InterpActiveBlue,
              modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = tr("Ví dụ", "Sample"),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              maxLines = 1
            )
          }

          OutlinedButton(
            onClick = { showHelpDialog = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, InterpCardBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 40.dp)
              .testTag("interp_help_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.HelpOutline,
              contentDescription = null,
              tint = InterpMutedText,
              modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = tr("Hướng dẫn", "Help"),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              maxLines = 1
            )
          }

          OutlinedButton(
            onClick = {
              if (selectedTab == 0) {
                sX1 = ""
                sT1 = ""
                sX = ""
                sX2 = ""
                sT2 = ""
              } else {
                dX1 = ""
                dX = ""
                dX2 = ""
                dY1 = ""
                dY = ""
                dY2 = ""
                dTv11 = ""
                dTv12 = ""
                dTv21 = ""
                dTv22 = ""
              }
              onShowMessage(str(lang, "Đã xóa dữ liệu nhập", "Cleared inputs"))
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, InterpClearRed.copy(alpha = 0.45f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 40.dp)
              .testTag("interp_clear_button")
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = null,
              tint = InterpClearRed,
              modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = tr("Xóa", "Clear"),
              style = MaterialTheme.typography.labelMedium,
              color = InterpClearRed,
              maxLines = 1
            )
          }
        }
      }

      // Segmented Mode Toggle (Single / Double) matching screenshot pill
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = InterpTrackBg,
        border = BorderStroke(1.dp, InterpCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          ModeToggleButton(
            label = tr("Nội suy đơn (Single)", "Single"),
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            modifier = Modifier
              .weight(1f)
              .testTag("interp_mode_single")
          )
          ModeToggleButton(
            label = tr("Nội suy kép (Double)", "Double"),
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            modifier = Modifier
              .weight(1f)
              .testTag("interp_mode_double")
          )
        }
      }

      if (selectedTab == 0) {
        SingleInterpolationCard(
          x1 = sX1,
          onX1Change = { sX1 = it },
          t1 = sT1,
          onT1Change = { sT1 = it },
          x = sX,
          onXChange = { sX = it },
          x2 = sX2,
          onX2Change = { sX2 = it },
          t2 = sT2,
          onT2Change = { sT2 = it },
          result = singleResult,
          hasZeroSpanError = singleZeroSpan,
          onCopyAnswer = { formatted ->
            clipboardManager.setText(AnnotatedString(formatted))
            onShowMessage(str(lang, "Đã sao chép kết quả: $formatted", "Copied answer: $formatted"))
          }
        )
      } else {
        DoubleInterpolationCard(
          x1 = dX1,
          onX1Change = { dX1 = it },
          x = dX,
          onXChange = { dX = it },
          x2 = dX2,
          onX2Change = { dX2 = it },
          y1 = dY1,
          onY1Change = { dY1 = it },
          y = dY,
          onYChange = { dY = it },
          y2 = dY2,
          onY2Change = { dY2 = it },
          tv11 = dTv11,
          onTv11Change = { dTv11 = it },
          tv12 = dTv12,
          onTv12Change = { dTv12 = it },
          tv21 = dTv21,
          onTv21Change = { dTv21 = it },
          tv22 = dTv22,
          onTv22Change = { dTv22 = it },
          result = doubleResult,
          hasZeroSpanX = doubleZeroSpanX,
          hasZeroSpanY = doubleZeroSpanY,
          onCopyResult = { formatted ->
            clipboardManager.setText(AnnotatedString(formatted))
            onShowMessage(str(lang, "Đã sao chép kết quả: $formatted", "Copied result: $formatted"))
          }
        )
      }

      Spacer(Modifier.height(16.dp))
    }
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = {
        Text(
          text = tr("Hướng dẫn Nội suy (Single & Double)", "Interpolation Guide"),
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = tr(
              "1. Nội suy đơn (Single Interpolation):",
              "1. Single Interpolation:"
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = tr(
              "Dùng khi tra bảng 1 chiều (ví dụ tra Thủy tĩnh theo mớn nước T_mean để tìm Displacement, TPC, MTC, LCF...). Nhập cặp (X1, T1), (X2, T2) và giá trị X cần tìm. Kết quả T hiển thị ngay lập tức.",
              "Use for 1D tables (e.g., Hydrostatic Table for Displacement, TPC, MTC, LCF at mean draft). Enter (X1, T1), (X2, T2), and target X to compute T immediately."
            ),
            style = MaterialTheme.typography.bodySmall
          )
          Text(
            text = "T = T1 + [(X - X1) / (X2 - X1)] × (T2 - T1)",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.primary
          )

          Text(
            text = tr(
              "2. Nội suy kép (Double Interpolation):",
              "2. Double Interpolation:"
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = tr(
              "Dùng cho bảng 2 chiều (ví dụ Trimming Table, Cross Curves KN theo mớn/Displacement X và Trim/Góc nghiêng Y). Nhập X1, X, X2 ở hàng trên; Y1, Y, Y2 ở cột trái; và 4 giá trị góc bảng TV11, TV12, TV21, TV22.",
              "Use for 2D tables (e.g., Trimming Table or KN Cross Curves by X and Y). Enter X1, X, X2 across the top, Y1, Y, Y2 down the left, and the 4 table corners TV11, TV12, TV21, TV22."
            ),
            style = MaterialTheme.typography.bodySmall
          )
          Text(
            text = tr(
              "Ghi chú: Cho phép nhập số âm (ví dụ Trim âm hoặc LCF) và dấu phẩy hoặc dấu chấm thập phân.",
              "Note: Negative values (e.g., negative Trim/LCF) and both decimal dot or comma are supported."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showHelpDialog = false }) {
          Text(tr("Đã hiểu", "Got it"))
        }
      }
    )
  }
}

@Composable
private fun ModeToggleButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(if (selected) InterpActiveBlue else Color.Transparent)
      .clickable(onClick = onClick)
      .minimumInteractiveComponentSize()
      .padding(horizontal = 10.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = if (selected) InterpActiveText else InterpMutedText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center
    )
  }
}

@Composable
private fun SingleInterpolationCard(
  x1: String,
  onX1Change: (String) -> Unit,
  t1: String,
  onT1Change: (String) -> Unit,
  x: String,
  onXChange: (String) -> Unit,
  x2: String,
  onX2Change: (String) -> Unit,
  t2: String,
  onT2Change: (String) -> Unit,
  result: SingleInterpolationResult?,
  hasZeroSpanError: Boolean,
  onCopyAnswer: (String) -> Unit
) {
  val formattedAnswer = result?.let { formatInterpolationNumber(it.answer) }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = InterpCardBg,
    border = BorderStroke(1.dp, InterpCardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = tr("NỘI SUY ĐƠN • SINGLE INTERPOLATION", "SINGLE INTERPOLATION"),
        style = MaterialTheme.typography.labelMedium.copy(
          letterSpacing = 1.3.sp,
          fontWeight = FontWeight.ExtraBold
        ),
        color = InterpAmber
      )

      // Column headers
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Spacer(Modifier.width(56.dp))
        Text(
          text = "X",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.ExtraBold,
          color = InterpAmber,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = "T",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.ExtraBold,
          color = InterpAmber,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f)
        )
      }

      // Row 1: X1, T1
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RowLabelText("1", Modifier.width(56.dp))
        InterpInputPill(
          value = x1,
          onValueChange = onX1Change,
          placeholder = "X1",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "single_x1_input"
        )
        InterpInputPill(
          value = t1,
          onValueChange = onT1Change,
          placeholder = "T1",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "single_t1_input"
        )
      }

      // Row Actual: X, [—]
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RowLabelText(tr("Actual", "Actual"), Modifier.width(56.dp))
        InterpInputPill(
          value = x,
          onValueChange = onXChange,
          placeholder = "X",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "single_x_input"
        )
        InterpInlineOutputPill(
          text = formattedAnswer ?: "—",
          isSolved = formattedAnswer != null,
          modifier = Modifier
            .weight(1f)
            .testTag("single_inline_answer")
        )
      }

      // Row 2: X2, T2
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RowLabelText("2", Modifier.width(56.dp))
        InterpInputPill(
          value = x2,
          onValueChange = onX2Change,
          placeholder = "X2",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "single_x2_input"
        )
        InterpInputPill(
          value = t2,
          onValueChange = onT2Change,
          placeholder = "T2",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          imeAction = ImeAction.Done,
          modifier = Modifier.weight(1f),
          testTag = "single_t2_input"
        )
      }

      if (hasZeroSpanError) {
        ZeroSpanWarningBanner(
          text = tr(
            "X1 và X2 không thể bằng nhau (không thể chia cho 0).",
            "X1 and X2 cannot be equal (division by zero)."
          )
        )
      }

      Spacer(Modifier.height(2.dp))

      // Bottom Answer Box
      ResultSummaryBox(
        title = tr("KẾT QUẢ • ANSWER", "ANSWER"),
        valueText = formattedAnswer ?: "—",
        isSolved = formattedAnswer != null,
        detailText = result?.let {
          val ratioPct = formatInterpolationNumber(it.ratioX * 100.0)
          tr(
            "Tỷ lệ nội suy: ${formatInterpolationNumber(it.ratioX)} ($ratioPct%)",
            "Ratio: ${formatInterpolationNumber(it.ratioX)} ($ratioPct%)"
          )
        },
        extrapolationWarning = if (result?.isExtrapolated == true) {
          tr(
            "Ngoại suy: X nằm ngoài khoảng X1..X2",
            "Extrapolated: X is outside X1..X2 range"
          )
        } else null,
        onCopy = formattedAnswer?.let { ans -> { onCopyAnswer(ans) } },
        testTag = "single_answer_box"
      )
    }
  }
}

@Composable
private fun DoubleInterpolationCard(
  x1: String,
  onX1Change: (String) -> Unit,
  x: String,
  onXChange: (String) -> Unit,
  x2: String,
  onX2Change: (String) -> Unit,
  y1: String,
  onY1Change: (String) -> Unit,
  y: String,
  onYChange: (String) -> Unit,
  y2: String,
  onY2Change: (String) -> Unit,
  tv11: String,
  onTv11Change: (String) -> Unit,
  tv12: String,
  onTv12Change: (String) -> Unit,
  tv21: String,
  onTv21Change: (String) -> Unit,
  tv22: String,
  onTv22Change: (String) -> Unit,
  result: DoubleInterpolationResult?,
  hasZeroSpanX: Boolean,
  hasZeroSpanY: Boolean,
  onCopyResult: (String) -> Unit
) {
  val formattedResult = result?.let { formatInterpolationNumber(it.result) }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = InterpCardBg,
    border = BorderStroke(1.dp, InterpCardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = tr("NỘI SUY KÉP • DOUBLE INTERPOLATION", "DOUBLE INTERPOLATION"),
        style = MaterialTheme.typography.labelMedium.copy(
          letterSpacing = 1.3.sp,
          fontWeight = FontWeight.ExtraBold
        ),
        color = InterpAmber
      )

      Spacer(Modifier.height(2.dp))

      // Row 0: [blank] | X1 | X | X2
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Spacer(Modifier.weight(1f))
        InterpInputPill(
          value = x1,
          onValueChange = onX1Change,
          placeholder = "X1",
          backgroundColor = InterpCreamCell,
          borderColor = InterpCreamBorder,
          modifier = Modifier.weight(1f),
          testTag = "double_x1_input"
        )
        InterpInputPill(
          value = x,
          onValueChange = onXChange,
          placeholder = "X",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "double_x_input"
        )
        InterpInputPill(
          value = x2,
          onValueChange = onX2Change,
          placeholder = "X2",
          backgroundColor = InterpCreamCell,
          borderColor = InterpCreamBorder,
          modifier = Modifier.weight(1f),
          testTag = "double_x2_input"
        )
      }

      // Row 1: Y1 | TV11 | [blank] | TV12
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        InterpInputPill(
          value = y1,
          onValueChange = onY1Change,
          placeholder = "Y1",
          backgroundColor = InterpCreamCell,
          borderColor = InterpCreamBorder,
          modifier = Modifier.weight(1f),
          testTag = "double_y1_input"
        )
        InterpInputPill(
          value = tv11,
          onValueChange = onTv11Change,
          placeholder = "TV11",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "double_tv11_input"
        )
        Spacer(Modifier.weight(1f))
        InterpInputPill(
          value = tv12,
          onValueChange = onTv12Change,
          placeholder = "TV12",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "double_tv12_input"
        )
      }

      // Row 2: Y | [blank] | [ ? ] | [blank]
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        InterpInputPill(
          value = y,
          onValueChange = onYChange,
          placeholder = "Y",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "double_y_input"
        )
        Spacer(Modifier.weight(1f))
        InterpInlineOutputPill(
          text = formattedResult ?: "?",
          isSolved = formattedResult != null,
          modifier = Modifier
            .weight(1f)
            .testTag("double_center_result")
        )
        Spacer(Modifier.weight(1f))
      }

      // Row 3: Y2 | TV21 | [blank] | TV22
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        InterpInputPill(
          value = y2,
          onValueChange = onY2Change,
          placeholder = "Y2",
          backgroundColor = InterpCreamCell,
          borderColor = InterpCreamBorder,
          modifier = Modifier.weight(1f),
          testTag = "double_y2_input"
        )
        InterpInputPill(
          value = tv21,
          onValueChange = onTv21Change,
          placeholder = "TV21",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          modifier = Modifier.weight(1f),
          testTag = "double_tv21_input"
        )
        Spacer(Modifier.weight(1f))
        InterpInputPill(
          value = tv22,
          onValueChange = onTv22Change,
          placeholder = "TV22",
          backgroundColor = InterpYellowCell,
          borderColor = InterpYellowCell,
          imeAction = ImeAction.Done,
          modifier = Modifier.weight(1f),
          testTag = "double_tv22_input"
        )
      }

      if (hasZeroSpanX || hasZeroSpanY) {
        val msg = when {
          hasZeroSpanX && hasZeroSpanY -> tr(
            "X1 = X2 và Y1 = Y2 không hợp lệ (chia cho 0).",
            "X1 = X2 and Y1 = Y2 are invalid (division by zero)."
          )
          hasZeroSpanX -> tr(
            "X1 và X2 không thể bằng nhau (chia cho 0).",
            "X1 and X2 cannot be equal (division by zero)."
          )
          else -> tr(
            "Y1 và Y2 không thể bằng nhau (chia cho 0).",
            "Y1 and Y2 cannot be equal (division by zero)."
          )
        }
        ZeroSpanWarningBanner(text = msg)
      }

      Spacer(Modifier.height(4.dp))

      // Bottom Result Box
      ResultSummaryBox(
        title = tr("KẾT QUẢ • RESULT", "RESULT"),
        valueText = formattedResult ?: "—",
        isSolved = formattedResult != null,
        detailText = result?.let {
          val vY1 = formatInterpolationNumber(it.interpAtY1)
          val vY2 = formatInterpolationNumber(it.interpAtY2)
          "TV(X, Y1) = $vY1  •  TV(X, Y2) = $vY2"
        },
        extrapolationWarning = if (result?.isExtrapolated == true) {
          val axes = buildList {
            if (result.isExtrapolatedX) add("X")
            if (result.isExtrapolatedY) add("Y")
          }.joinToString(" & ")
          tr(
            "Ngoại suy: $axes nằm ngoài khoảng mốc bảng",
            "Extrapolated: $axes outside table bounds"
          )
        } else null,
        onCopy = formattedResult?.let { res -> { onCopyResult(res) } },
        testTag = "double_result_box"
      )
    }
  }
}

@Composable
private fun RowLabelText(
  text: String,
  modifier: Modifier = Modifier
) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    fontWeight = FontWeight.SemiBold,
    color = InterpMutedText,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier
  )
}

@Composable
private fun InterpInputPill(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  backgroundColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
  imeAction: ImeAction = ImeAction.Next,
  testTag: String? = null
) {
  val pillModifier = modifier
    .height(48.dp)
    .clip(RoundedCornerShape(10.dp))
    .background(backgroundColor)
    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
    .padding(horizontal = 6.dp)
    .let { if (testTag != null) it.testTag(testTag) else it }

  Box(
    modifier = pillModifier,
    contentAlignment = Alignment.Center
  ) {
    BasicTextField(
      value = value,
      onValueChange = { raw ->
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == "-" || normalized.matches(DecimalRegex)) {
          onValueChange(normalized)
        }
      },
      singleLine = true,
      textStyle = TextStyle(
        color = InterpCellInk,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Center
      ),
      cursorBrush = SolidColor(InterpCellInk),
      keyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Decimal,
        imeAction = imeAction
      ),
      modifier = Modifier
        .fillMaxWidth()
        .clearOnFocus(value) { onValueChange("") },
      decorationBox = { innerTextField ->
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center
        ) {
          if (value.isEmpty()) {
            Text(
              text = placeholder,
              color = InterpCellPlaceholder,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Clip
            )
          }
          innerTextField()
        }
      }
    )
  }
}

@Composable
private fun InterpInlineOutputPill(
  text: String,
  isSolved: Boolean,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(InterpInlineBoxBg)
      .border(
        width = 1.dp,
        color = if (isSolved) InterpAnswerBorder else InterpCardBorder,
        shape = RoundedCornerShape(10.dp)
      )
      .padding(horizontal = 6.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      style = TextStyle(
        color = InterpAnswerAccent,
        fontSize = if (isSolved) 14.sp else 16.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Center
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun ZeroSpanWarningBanner(text: String) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = InterpClearRed.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, InterpClearRed.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = Icons.Filled.Warning,
        contentDescription = null,
        tint = InterpClearRed,
        modifier = Modifier.size(16.dp)
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = InterpClearRed,
        fontWeight = FontWeight.Medium
      )
    }
  }
}

@Composable
private fun ResultSummaryBox(
  title: String,
  valueText: String,
  isSolved: Boolean,
  detailText: String?,
  extrapolationWarning: String?,
  onCopy: (() -> Unit)?,
  testTag: String
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = InterpAnswerBg,
    border = BorderStroke(1.dp, InterpAnswerBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 1.0.sp,
            fontWeight = FontWeight.Bold
          ),
          color = InterpAnswerAccent
        )
        if (onCopy != null) {
          IconButton(
            onClick = onCopy,
            modifier = Modifier
              .size(36.dp)
              .minimumInteractiveComponentSize()
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = tr("Sao chép kết quả", "Copy result"),
              tint = InterpAnswerAccent,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      Text(
        text = valueText,
        style = TextStyle(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 26.sp,
          color = if (isSolved) Color.White else InterpMutedText
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      if (detailText != null) {
        Text(
          text = detailText,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
          color = InterpMutedText
        )
      }

      if (extrapolationWarning != null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = InterpAmber,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = extrapolationWarning,
            style = MaterialTheme.typography.labelSmall,
            color = InterpAmber,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}

private fun parseDoubleOrNull(raw: String): Double? {
  val trimmed = raw.trim().replace(',', '.')
  if (trimmed.isEmpty() || trimmed == "-" || trimmed == "." || trimmed == "-.") return null
  return trimmed.toDoubleOrNull()?.takeIf { it.isFinite() }
}

private fun formatInterpolationNumber(value: Double): String {
  if (!value.isFinite()) return "—"
  val rounded = BigDecimal.valueOf(value)
    .setScale(6, RoundingMode.HALF_UP)
    .stripTrailingZeros()
  val normalized = if (rounded.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else rounded
  return normalized.toPlainString()
}
