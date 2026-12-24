package com.example

import android.net.Uri
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AdminRoute
import com.example.model.AnswerKeyEntry
import com.example.model.ExtractedQuestionRecord
import com.example.model.PdfAnswerSource
import com.example.model.PdfDuplicateStatus
import com.example.model.PdfImportLogic
import com.example.model.PdfQuestionType
import com.example.model.PdfValidationOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfImportTest {

    @Test
    fun validatePdfFileMeta_acceptsValidAndRejectsInvalid() {
        assertTrue(
            PdfImportLogic.validatePdfFileMeta("kcet_2025.pdf", "application/pdf", 2 * 1024 * 1024)
                is PdfValidationOutcome.Valid
        )
        assertTrue(
            PdfImportLogic.validatePdfFileMeta("notes.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 5000)
                is PdfValidationOutcome.Invalid
        )
        assertTrue(
            PdfImportLogic.validatePdfFileMeta("photo.png", "image/png", 5000)
                is PdfValidationOutcome.Invalid
        )
        assertTrue(
            PdfImportLogic.validatePdfFileMeta("empty.pdf", "application/pdf", 0)
                is PdfValidationOutcome.Invalid
        )
        assertTrue(
            PdfImportLogic.validatePdfFileMeta("huge.pdf", "application/pdf", 30L * 1024 * 1024, maxSizeMb = 25)
                is PdfValidationOutcome.Invalid
        )
    }

    @Test
    fun parsePageRange_handlesBlankRangesAndClamps() {
        assertEquals(listOf(1, 2, 3, 4), PdfImportLogic.parsePageRange("", 4))
        assertEquals(listOf(1, 2, 3), PdfImportLogic.parsePageRange("1-3", 10))
        assertEquals(listOf(2, 5, 6, 7), PdfImportLogic.parsePageRange("2, 5-7, 99", 10))
        assertEquals(listOf(1, 2, 3, 4, 5), PdfImportLogic.parsePageRange("invalid", 5))
    }

    @Test
    fun classifyDuplicate_detectsExactAndPossibleDuplicates() {
        val bank = listOf(
            AdminQuestionRecord(
                id = "q_exact",
                questionText = "Calculate the electric potential at a point 2 m away from a charge of 4 microcoulomb.",
                options = listOf("18 kV", "9 kV", "36 kV", "4.5 kV")
            ),
            AdminQuestionRecord(
                id = "q_sim",
                questionText = "What is the SI unit of magnetic flux density in a uniform magnetic field?",
                options = listOf("Tesla", "Weber", "Henry", "Gauss")
            )
        )

        val (exactStatus, exactId) = PdfImportLogic.classifyDuplicate(
            "Calculate the electric potential at a point 2 m away from a charge of 4 microcoulomb",
            listOf("18 kV", "9 kV", "36 kV", "4.5 kV"),
            bank
        )
        assertEquals(PdfDuplicateStatus.EXACT_DUPLICATE, exactStatus)
        assertEquals("q_exact", exactId)

        val (possStatus, possId) = PdfImportLogic.classifyDuplicate(
            "What is the SI unit of magnetic flux density in a magnetic field?",
            listOf("Tesla", "Weber", "Henry", "Gauss"),
            bank
        )
        assertTrue(possStatus == PdfDuplicateStatus.POSSIBLE_DUPLICATE || possStatus == PdfDuplicateStatus.EXACT_DUPLICATE)
        assertEquals("q_sim", possId)

        val (uniqStatus, uniqId) = PdfImportLogic.classifyDuplicate(
            "Derive the mirror formula relating object distance, image distance and focal length.",
            emptyList(),
            bank
        )
        assertEquals(PdfDuplicateStatus.UNIQUE, uniqStatus)
        assertEquals("", uniqId)
    }

    @Test
    fun matchAnswerKeyEntry_respectsSectionAndSubjectRestartedNumbering() {
        val entries = listOf(
            AnswerKeyEntry(section = "A", subject = "Physics", questionNumber = 1, answerText = "B", answerIndex = 1),
            AnswerKeyEntry(section = "B", subject = "Chemistry", questionNumber = 1, answerText = "D", answerIndex = 3)
        )
        val matchA = PdfImportLogic.matchAnswerKeyEntry(1, "A", "Physics", "", entries)
        val matchB = PdfImportLogic.matchAnswerKeyEntry(1, "B", "Chemistry", "", entries)
        val mismatchC = PdfImportLogic.matchAnswerKeyEntry(1, "C", "Mathematics", "", entries)

        assertEquals("B", matchA?.answerText)
        assertEquals("D", matchB?.answerText)
        assertNull(mismatchC)
    }

    @Test
    fun validateForPublish_blocksUnapprovedMissingConflictAndMissingDiagram() {
        val valid = ExtractedQuestionRecord(
            questionNumber = 1,
            subject = "Physics",
            chapter = "Electrostatics",
            questionType = PdfQuestionType.SINGLE_MCQ.code,
            questionText = "Which law gives the force between two point charges?",
            options = listOf("Coulomb's law", "Ohm's law", "Faraday's law", "Lenz's law"),
            correctAnswerIndex = 0,
            answerSource = PdfAnswerSource.EXTRACTED.code,
            reviewStatus = "approved"
        )
        assertTrue(PdfImportLogic.validateForPublish(valid).isValid)

        assertFalse(PdfImportLogic.validateForPublish(valid.copy(reviewStatus = "pending")).isValid)
        assertFalse(PdfImportLogic.validateForPublish(valid.copy(correctAnswerIndex = null)).isValid)
        assertFalse(PdfImportLogic.validateForPublish(valid.copy(answerSource = PdfAnswerSource.CONFLICTING.code)).isValid)
        assertFalse(PdfImportLogic.validateForPublish(valid.copy(diagramRequired = true, diagramLocalPath = "", diagramUrl = "")).isValid)
        assertTrue(PdfImportLogic.validateForPublish(valid.copy(diagramRequired = true, diagramLocalPath = "/tmp/diag.png")).isValid)
    }

    @Test
    fun pdfRoutes_enforceParsingAndRbac() {
        assertEquals(AdminRoute.UploadPdf, AdminRoute.fromUri(Uri.parse("studyarena://admin/questions/upload-pdf")))
        assertEquals(AdminRoute.ImportHistory, AdminRoute.fromUri(Uri.parse("studyarena://admin/questions/import-history")))
        assertEquals(AdminRoute.PendingReview, AdminRoute.fromUri(Uri.parse("studyarena://admin/questions/pending")))
        assertEquals(AdminRoute.PublishedQuestions, AdminRoute.fromUri(Uri.parse("studyarena://admin/questions/published")))
        assertEquals(AdminRoute.ReviewImport("imp_123"), AdminRoute.fromUri(Uri.parse("studyarena://admin/questions/review/imp_123")))
        assertEquals(AdminRoute.EditQuestion("q_42"), AdminRoute.fromUri(Uri.parse("studyarena://admin/questions/edit/q_42")))

        assertTrue(AdminRole.SUPER_ADMIN.canAccess(AdminRoute.UploadPdf))
        assertTrue(AdminRole.CONTENT_MANAGER.canAccess(AdminRoute.ReviewImport("imp_1")))
        assertFalse(AdminRole.ANALYTICS_VIEWER.canAccess(AdminRoute.UploadPdf))
        assertFalse(AdminRole.ANALYTICS_VIEWER.canAccess(AdminRoute.ReviewImport("imp_1")))
        assertFalse(AdminRole.MODERATOR.canAccess(AdminRoute.UploadPdf))
        assertFalse(AdminRole.NONE.canAccess(AdminRoute.UploadPdf))
        assertFalse(AdminRole.NONE.canAccess(AdminRoute.ImportHistory))
    }

    @Test
    fun publishedContentBridge_mergesIntoStudentQuestionBankAndExamCatalog() {
        val publishedQ = AdminQuestionRecord(
            id = "pub_test_1",
            exam = "KCET",
            subject = "Physics",
            chapter = "Electric Charges and Fields",
            topic = "Dipole",
            difficulty = "EASY",
            questionText = "What is the SI unit of electric dipole moment?",
            options = listOf("C/m", "C m", "N/C", "C/m^2"),
            correctAnswer = "B",
            explanation = "p = q * d gives coulomb-metre.",
            publicationStatus = "PUBLISHED"
        )
        com.example.data.QuestionBank.updatePublishedQuestions(listOf(publishedQ))
        val chapterQs = com.example.data.QuestionBank.questionsForChapter("phy_electrostatics", "Mixed")
        assertTrue(chapterQs.any { it.id == "fb_pub_test_1" && it.correctAnswerIndex == 1 })
        com.example.data.QuestionBank.updatePublishedQuestions(emptyList())

        val mock = com.example.model.MockTestConfiguration(
            id = "mock_pub_1",
            title = "KCET 2025 Imported Paper",
            exam = "KCET",
            subjects = listOf("Physics", "Chemistry", "Mathematics"),
            questionCount = 60,
            durationMinutes = 80,
            maxMarks = 60.0,
            negativeMarking = 0.0,
            status = "PUBLISHED"
        )
        com.example.util.ExamCatalog.updatePublishedMockTests(listOf(mock))
        assertTrue(com.example.util.ExamCatalog.mockTestsForExam("KCET").any { it.title == "KCET 2025 Imported Paper" })
        com.example.util.ExamCatalog.updatePublishedMockTests(emptyList())
    }
}
