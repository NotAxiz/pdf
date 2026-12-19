package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PdfEnginesRobolectricTest {

  @Test
  fun `create extract encrypt and decrypt pdf works end to end`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    PDFBoxResourceLoader.init(context)

    val tempPdf = File(context.cacheDir, "unit_test_doc.pdf")
    val encryptedPdf = File(context.cacheDir, "unit_test_locked.pdf")
    try {
      PDDocument().use { doc ->
        val page = PDPage(PDRectangle.A4)
        doc.addPage(page)
        PDPageContentStream(doc, page).use { cs ->
          cs.beginText()
          cs.setFont(PDType1Font.HELVETICA, 12f)
          cs.newLineAtOffset(50f, 700f)
          cs.showText("FolioPDF Verification Document")
          cs.endText()
        }
        doc.save(tempPdf)
      }
      assertTrue(tempPdf.exists())

      PDDocument.load(tempPdf).use { doc ->
        val text = PDFTextStripper().getText(doc)
        assertTrue(text.contains("FolioPDF Verification Document"))

        val ap = AccessPermission().apply { setCanPrint(false) }
        val spp = StandardProtectionPolicy("owner123", "user123", ap)
        spp.encryptionKeyLength = 128
        doc.protect(spp)
        doc.save(encryptedPdf)
      }

      PDDocument.load(encryptedPdf, "user123").use { locked ->
        assertTrue(locked.isEncrypted)
        assertFalse(locked.currentAccessPermission.canPrint())
        assertEquals(1, locked.numberOfPages)
      }
    } finally {
      tempPdf.delete()
      encryptedPdf.delete()
    }
  }
}
