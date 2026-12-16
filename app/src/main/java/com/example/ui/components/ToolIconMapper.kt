package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BatchPrediction
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Html
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.PdfToolId

fun PdfToolId.icon(): ImageVector =
  when (this) {
    PdfToolId.MERGE -> Icons.Rounded.MergeType
    PdfToolId.SPLIT -> Icons.Rounded.CallSplit
    PdfToolId.ORGANIZE -> Icons.Rounded.ViewAgenda
    PdfToolId.ROTATE -> Icons.Rounded.RotateRight
    PdfToolId.CROP -> Icons.Rounded.Crop
    PdfToolId.EXTRACT_PAGES -> Icons.Rounded.FileCopy
    PdfToolId.CREATE_BLANK -> Icons.Rounded.NoteAdd
    PdfToolId.COMPRESS -> Icons.Rounded.Compress
    PdfToolId.REPAIR -> Icons.Rounded.AutoFixHigh
    PdfToolId.FLATTEN -> Icons.Rounded.LayersClear
    PdfToolId.COMPARE -> Icons.Rounded.CompareArrows
    PdfToolId.IMAGES_TO_PDF -> Icons.Rounded.PhotoLibrary
    PdfToolId.PDF_TO_IMAGES -> Icons.Rounded.Image
    PdfToolId.TEXT_TO_PDF -> Icons.Rounded.TextFields
    PdfToolId.HTML_TO_PDF -> Icons.Rounded.Html
    PdfToolId.PDF_TO_TEXT -> Icons.Rounded.Description
    PdfToolId.PDF_TO_DOCX -> Icons.Rounded.EditNote
    PdfToolId.EXTRACT_IMAGES -> Icons.Rounded.PhotoLibrary
    PdfToolId.OCR_PDF -> Icons.Rounded.FindInPage
    PdfToolId.SCAN_CAMERA -> Icons.Rounded.DocumentScanner
    PdfToolId.PROTECT -> Icons.Rounded.Lock
    PdfToolId.UNLOCK -> Icons.Rounded.LockOpen
    PdfToolId.REDACT -> Icons.Rounded.PrivacyTip
    PdfToolId.WATERMARK -> Icons.Rounded.BrandingWatermark
    PdfToolId.REMOVE_METADATA -> Icons.Rounded.LayersClear
    PdfToolId.PAGE_NUMBERS -> Icons.Rounded.FormatListNumbered
    PdfToolId.BATCH_PROCESS -> Icons.Rounded.BatchPrediction
    PdfToolId.SIGNATURES -> Icons.Rounded.Draw
  }
