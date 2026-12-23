package com.example.util

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.data.model.LedgerSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object ExportHelper {
    // Keep reference to prevent GC before Android PrintManager finishes layout/render.
    private var activePrintWebView: WebView? = null

    fun buildCsv(snapshot: LedgerSnapshot): String {
        val rows = mutableListOf<List<String>>()
        val header = buildList {
            add("ক্রম")
            add("কর্মীর নাম")
            add("শুরুর বকেয়া")
            add("মোট আদায়")
            add("অবশিষ্ট")
            add("আদায় %")
            snapshot.dates.forEach { add(BengaliFormat.formatDateDisplay(it)) }
            add("মোট অর্জন")
        }
        rows.add(header)

        snapshot.workers.forEachIndexed { index, worker ->
            val total = worker.totalFor(snapshot.dates)
            val balance = worker.balanceFor(snapshot.dates)
            val rate = "%.2f".format(worker.rateFor(snapshot.dates))
            rows.add(
                buildList {
                    add((index + 1).toString())
                    add(worker.name)
                    add(worker.opening.toLong().toString())
                    add(total.toLong().toString())
                    add(balance.toLong().toString())
                    add(rate)
                    snapshot.dates.forEach { date ->
                        add(worker.amountOn(date).toLong().toString())
                    }
                    add(total.toLong().toString())
                }
            )
        }

        val totalRow = buildList {
            add("")
            add("সর্বমোট")
            add(snapshot.totalOpening.toLong().toString())
            add(snapshot.totalCollected.toLong().toString())
            add(snapshot.totalRemaining.toLong().toString())
            add("%.2f".format(snapshot.overallRate))
            snapshot.dates.forEach { date ->
                add(snapshot.dateTotal(date).toLong().toString())
            }
            add(snapshot.totalCollected.toLong().toString())
        }
        rows.add(totalRow)

        val csvBody = rows.joinToString("\r\n") { row ->
            row.joinToString(",") { cell ->
                "\"${cell.replace("\"", "\"\"")}\""
            }
        }
        return "\uFEFF$csvBody"
    }

    /**
     * Generates JSON strictly compatible with the HTML version ({ dates, workers, next })
     * plus an optional meta object preserving title & date range.
     */
    fun buildBackupJson(snapshot: LedgerSnapshot): String {
        val root = JSONObject()
        val datesArr = JSONArray()
        snapshot.dates.forEach { datesArr.put(it) }
        root.put("dates", datesArr)

        val workersArr = JSONArray()
        snapshot.workers.forEach { w ->
            val wObj = JSONObject()
            wObj.put("id", w.id)
            wObj.put("name", w.name)
            wObj.put("opening", w.opening)
            val valuesObj = JSONObject()
            snapshot.dates.forEach { date ->
                val v = w.amountOn(date)
                if (v > 0.0) valuesObj.put(date, v)
            }
            wObj.put("values", valuesObj)
            workersArr.put(wObj)
        }
        root.put("workers", workersArr)
        root.put("next", max(snapshot.nextWorkerId, (snapshot.workers.maxOfOrNull { it.id } ?: 0) + 1))

        val metaObj = JSONObject().apply {
            put("title", snapshot.title)
            put("from", snapshot.dateFrom)
            put("to", snapshot.dateTo)
        }
        root.put("meta", metaObj)
        return root.toString(2)
    }

    fun shareCsv(context: Context, snapshot: LedgerSnapshot) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "SKS_Lalpur_Bokeya_Report.csv")
        file.writeText(buildCsv(snapshot), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, snapshot.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "CSV রিপোর্ট শেয়ার করুন"))
    }

    fun buildPrintableHtml(snapshot: LedgerSnapshot): String {
        fun esc(text: String): String = text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        val printedAt = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(Date())
        val dateHeaders = snapshot.dates.joinToString("") {
            "<th>${esc(BengaliFormat.formatDateDisplay(it))}</th>"
        }

        val bodyRows = snapshot.workers.mapIndexed { i, w ->
            val total = w.totalFor(snapshot.dates)
            val balance = w.balanceFor(snapshot.dates)
            val rate = BengaliFormat.formatPercentBn(w.rateFor(snapshot.dates), 2)
            val dateCells = snapshot.dates.joinToString("") { d ->
                val v = w.amountOn(d)
                "<td>${if (v > 0.0) BengaliFormat.formatNumberBn(v) else "—"}</td>"
            }
            """
            <tr>
              <td>${BengaliFormat.toBengaliDigits((i + 1).toString())}</td>
              <td class="name">${esc(w.name)}</td>
              <td class="num">${BengaliFormat.formatNumberBn(w.opening)}</td>
              <td class="num bold">${BengaliFormat.formatNumberBn(total)}</td>
              <td class="num">${BengaliFormat.formatNumberBn(balance)}</td>
              <td class="pct">$rate</td>
              $dateCells
              <td class="num bold">${BengaliFormat.formatNumberBn(total)}</td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val dateFooters = snapshot.dates.joinToString("") { d ->
            "<td>${BengaliFormat.formatNumberBn(snapshot.dateTotal(d))}</td>"
        }

        return """
        <!doctype html>
        <html lang="bn">
        <head>
          <meta charset="utf-8">
          <title>${esc(snapshot.title)}</title>
          <style>
            @page { size: landscape; margin: 10mm; }
            body { font-family: "Noto Sans Bengali", "Hind Siliguri", sans-serif; color: #172033; margin: 0; padding: 0; }
            .hdr { border-bottom: 2px solid #172f91; padding-bottom: 8px; margin-bottom: 10px; display: flex; justify-content: space-between; align-items: flex-end; }
            .brand { font-size: 16px; font-weight: 800; color: #172f91; }
            .sub { font-size: 10px; color: #475569; margin-top: 2px; }
            .meta { text-align: right; font-size: 10px; color: #334155; }
            .kpis { display: flex; gap: 8px; margin-bottom: 10px; }
            .kpi { flex: 1; border: 1px solid #cbd5e1; border-radius: 6px; padding: 6px 8px; background: #f8fafc; }
            .kpi small { font-size: 9px; color: #64748b; display: block; }
            .kpi strong { font-size: 13px; color: #172f91; }
            .kpi.green strong { color: #16845b; }
            table { border-collapse: collapse; width: 100%; font-size: 9px; }
            th { background: #172f91; color: #fff; border: 1px solid #10236c; padding: 5px 3px; text-align: center; }
            td { border: 1px solid #cbd5e1; padding: 4px 3px; text-align: center; }
            tbody tr:nth-child(even) td { background: #f7f8fd; }
            td.name { text-align: left; font-weight: 600; min-width: 110px; }
            td.num { text-align: right; }
            td.bold { font-weight: 700; }
            td.pct { color: #16845b; font-weight: 700; }
            tfoot td { background: #e3e9f8; font-weight: 800; border-top: 2px solid #172f91; }
            .foot-note { margin-top: 10px; font-size: 9px; color: #64748b; display: flex; justify-content: space-between; }
          </style>
        </head>
        <body>
          <div class="hdr">
            <div>
              <div class="brand">SKS LALPUR · ${esc(snapshot.title)}</div>
              <div class="sub">SKS Foundation · লালপুর শাখা · নাটোর এরিয়া · পাবনা জোন · রাজশাহী ডিভিশন</div>
            </div>
            <div class="meta">
              হিসাবকাল: ${esc(snapshot.dateFrom)} – ${esc(snapshot.dateTo)}<br>
              প্রিন্ট সময়: $printedAt
            </div>
          </div>
          <div class="kpis">
            <div class="kpi"><small>মোট প্রাথমিক বকেয়া</small><strong>${BengaliFormat.formatBdt(snapshot.totalOpening)}</strong></div>
            <div class="kpi green"><small>সর্বমোট আদায়</small><strong>${BengaliFormat.formatBdt(snapshot.totalCollected)}</strong></div>
            <div class="kpi"><small>অবশিষ্ট বকেয়া</small><strong>${BengaliFormat.formatBdt(snapshot.totalRemaining)}</strong></div>
            <div class="kpi green"><small>আদায়ের হার</small><strong>${BengaliFormat.formatPercentBn(snapshot.overallRate, 2)}</strong></div>
          </div>
          <table>
            <thead>
              <tr>
                <th>ক্রম</th>
                <th>কর্মীর নাম</th>
                <th>শুরুর বকেয়া</th>
                <th>মোট আদায়</th>
                <th>অবশিষ্ট</th>
                <th>আদায় %</th>
                $dateHeaders
                <th>মোট অর্জন</th>
              </tr>
            </thead>
            <tbody>
              $bodyRows
            </tbody>
            <tfoot>
              <tr>
                <td colspan="2">সর্বমোট</td>
                <td class="num">${BengaliFormat.formatNumberBn(snapshot.totalOpening)}</td>
                <td class="num">${BengaliFormat.formatNumberBn(snapshot.totalCollected)}</td>
                <td class="num">${BengaliFormat.formatNumberBn(snapshot.totalRemaining)}</td>
                <td class="pct">${BengaliFormat.formatPercentBn(snapshot.overallRate, 2)}</td>
                $dateFooters
                <td class="num">${BengaliFormat.formatNumberBn(snapshot.totalCollected)}</td>
              </tr>
            </tfoot>
          </table>
          <div class="foot-note">
            <span>প্রস্তুতকৃত: SKS Lalpur Android App</span>
            <span>শাখা ব্যবস্থাপকের স্বাক্ষর: ________________________</span>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun printReport(context: Context, snapshot: LedgerSnapshot) {
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = false
        }
        activePrintWebView = webView
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean = true

            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager =
                    context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val jobName = "SKS_Lalpur_Bokeya_Report"
                val adapter = webView.createPrintDocumentAdapter(jobName)
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, adapter, attributes)
            }
        }
        webView.loadDataWithBaseURL(
            null,
            buildPrintableHtml(snapshot),
            "text/html",
            "UTF-8",
            null,
        )
    }
}
