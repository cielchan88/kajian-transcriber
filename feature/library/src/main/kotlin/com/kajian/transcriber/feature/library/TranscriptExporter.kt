package com.kajian.transcriber.feature.library

import com.kajian.transcriber.core.data.db.SegmentEntity
import org.apache.poi.xwpf.usermodel.ParagraphAlignment
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileOutputStream

/**
 * Writes transcript segments as plain text or DOCX. The DOCX path uses
 * Apache POI: Arabic-tagged segments are emitted right-to-left so that
 * downstream readers (Word, LibreOffice) preserve directionality.
 */
object TranscriptExporter {

    fun writeTxt(file: File, segments: List<SegmentEntity>) {
        file.bufferedWriter().use { w ->
            for (s in segments) {
                w.write("[${formatTs(s.startMs)}] ")
                w.write(s.text)
                w.newLine()
            }
        }
    }

    fun writeDocx(file: File, segments: List<SegmentEntity>) {
        val doc = XWPFDocument()
        for (s in segments) {
            val p = doc.createParagraph()
            if (s.language == "ar") {
                p.alignment = ParagraphAlignment.RIGHT
                val pPr = p.ctp.pPr ?: p.ctp.addNewPPr()
                if (pPr.bidi == null) pPr.addNewBidi()
            }
            val run = p.createRun()
            if (s.language == "ar") {
                run.fontFamily = "Amiri"
                run.fontSize = 16
                run.isRightToLeft = true
            }
            run.setText("[${formatTs(s.startMs)}] ${s.text}")
        }
        FileOutputStream(file).use { doc.write(it) }
        doc.close()
    }

    private fun formatTs(ms: Long): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val sec = totalSec % 60
        return "%02d:%02d:%02d".format(h, m, sec)
    }
}
