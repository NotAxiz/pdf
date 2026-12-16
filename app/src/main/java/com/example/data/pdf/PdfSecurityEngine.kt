package com.example.data.pdf

import com.example.domain.model.PdfDocumentItem
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class PdfSecurityEngine @Inject constructor(
  private val storage: PdfWorkspaceStorage,
) {
  suspend fun protectPdf(
    doc: PdfDocumentItem,
    userPassword: String,
    ownerPassword: String,
    allowPrinting: Boolean,
    allowCopying: Boolean,
    allowEditing: Boolean,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(userPassword.isNotBlank() || ownerPassword.isNotBlank()) {
          "Enter at least a user or owner password."
        }
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          val permissions =
            AccessPermission().apply {
              setCanPrint(allowPrinting)
              setCanPrintDegraded(allowPrinting)
              setCanExtractContent(allowCopying)
              setCanExtractForAccessibility(allowCopying)
              setCanModify(allowEditing)
              setCanModifyAnnotations(allowEditing)
              setCanFillInForm(allowEditing)
              setCanAssembleDocument(allowEditing)
            }
          val effectiveOwner = ownerPassword.ifBlank { userPassword }
          val policy =
            StandardProtectionPolicy(effectiveOwner, userPassword, permissions).apply {
              encryptionKeyLength = 128
              setPreferAES(true)
            }
          pdDoc.protect(policy)
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(
          file = outFile,
          title = outFile.nameWithoutExtension,
          folderName = doc.folderName,
          pageCount = doc.pageCount,
          isEncrypted = true,
        )
      }
    }

  suspend fun unlockPdf(
    doc: PdfDocumentItem,
    password: String,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        try {
          PDDocument.load(src, password, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
            pdDoc.isAllSecurityToBeRemoved = true
            pdDoc.save(outFile)
          }
        } catch (_: InvalidPasswordException) {
          error("Incorrect password. Authorization is required to decrypt this PDF.")
        }
        storage.registerLocalPdfFile(
          file = outFile,
          title = outFile.nameWithoutExtension,
          folderName = doc.folderName,
        )
      }
    }

  suspend fun removeMetadata(
    doc: PdfDocumentItem,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          pdDoc.documentInformation = PDDocumentInformation()
          pdDoc.documentCatalog.metadata = null
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(
          file = outFile,
          title = outFile.nameWithoutExtension,
          folderName = doc.folderName,
        )
      }
    }
}
