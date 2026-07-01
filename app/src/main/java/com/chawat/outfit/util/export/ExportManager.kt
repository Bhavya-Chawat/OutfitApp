package com.chawat.outfit.util.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.chawat.outfit.data.local.entity.StoreWithContacts
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.dhatim.fastexcel.Workbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportManager {

    private fun getExportDir(context: Context): File {
        val dir = File(context.filesDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getTimestamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

    fun exportToCsv(context: Context, stores: List<StoreWithContacts>, customFileName: String? = null): File {
        val fileName = customFileName?.let { if (it.endsWith(".csv")) it else "$it.csv" } ?: "outfit_export_${getTimestamp()}.csv"
        val file = File(getExportDir(context), fileName)
        val builder = java.lang.StringBuilder()
        
        // Header
        builder.append("ID,Shop Name,Address,Area,City,Pincode,State,GSTIN,Email,Website,Categories,Rating,Notes,Contacts\n")
        
        stores.forEach { (store, contacts) ->
            val allContactsStr = contacts.joinToString(" | ") { c -> (c.name?.let { "$it - " } ?: "") + c.phone }
            
            val row = listOf(
                store.id.toString(),
                escapeCsv(store.shopName),
                escapeCsv(store.address),
                escapeCsv(store.area),
                escapeCsv(store.city),
                escapeCsv(store.pincode),
                escapeCsv(store.state),
                escapeCsv(store.gstin),
                escapeCsv(store.email),
                escapeCsv(store.website),
                escapeCsv(store.categories.joinToString("; ")),
                store.rating.toString(),
                escapeCsv(store.notes),
                escapeCsv(allContactsStr)
            )
            builder.append(row.joinToString(",")).append("\n")
        }
        
        file.writeText(builder.toString())
        return file
    }

    private fun escapeCsv(value: String?): String {
        if (value.isNullOrBlank()) return ""
        var escaped = value.replace("\"", "\"\"")
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            escaped = "\"$escaped\""
        }
        return escaped
    }

    fun exportToExcel(context: Context, stores: List<StoreWithContacts>, customFileName: String? = null): File {
        val fileName = customFileName?.let { if (it.endsWith(".xlsx")) it else "$it.xlsx" } ?: "outfit_export_${getTimestamp()}.xlsx"
        val file = File(getExportDir(context), fileName)
        FileOutputStream(file).use { os ->
            val wb = Workbook(os, "OutfitApp", "1.0")
            val ws = wb.newWorksheet("Stores")
            
            // Header
            val headers = listOf("ID", "Shop Name", "Address", "Area", "City", "Pincode", "State", "GSTIN", "Email", "Website", "Categories", "Rating", "Notes", "Contacts")
            headers.forEachIndexed { col, header ->
                ws.value(0, col, header)
                ws.style(0, col).bold().set()
            }
            
            // Data
            stores.forEachIndexed { index, (store, contacts) ->
                val row = index + 1
                val allContactsStr = contacts.joinToString(" \n ") { c -> (c.name?.let { "$it - " } ?: "") + c.phone }
                
                ws.value(row, 0, store.id.toString())
                ws.value(row, 1, store.shopName)
                ws.value(row, 2, store.address)
                ws.value(row, 3, store.area ?: "")
                ws.value(row, 4, store.city ?: "")
                ws.value(row, 5, store.pincode ?: "")
                ws.value(row, 6, store.state ?: "")
                ws.value(row, 7, store.gstin ?: "")
                ws.value(row, 8, store.email ?: "")
                ws.value(row, 9, store.website ?: "")
                ws.value(row, 10, store.categories.joinToString("; "))
                ws.value(row, 11, store.rating)
                ws.value(row, 12, store.notes ?: "")
                ws.value(row, 13, allContactsStr)
            }
            wb.finish()
        }
        return file
    }

    fun exportToJson(context: Context, stores: List<StoreWithContacts>, customFileName: String? = null): File {
        val fileName = customFileName?.let { if (it.endsWith(".json")) it else "$it.json" } ?: "outfit_export_${getTimestamp()}.json"
        val file = File(getExportDir(context), fileName)
        // Normally we'd serialize StoreWithContacts directly, but let's use a custom lightweight map 
        // to avoid serialization issues with Room entity annotations
        
        val jsonList = stores.map { item ->
            mapOf(
                "store" to mapOf(
                    "id" to item.store.id,
                    "shopName" to item.store.shopName,
                    "address" to item.store.address,
                    "area" to item.store.area,
                    "city" to item.store.city,
                    "gstin" to item.store.gstin,
                    "categories" to item.store.categories
                ),
                "contacts" to item.contacts.map { c ->
                    mapOf("name" to c.name, "phone" to c.phone)
                }
            )
        }
        
        // Use kotlinx serialization to write generic structures
        val json = kotlinx.serialization.json.Json { prettyPrint = true }
        // For simplicity with generic maps, we can just use toString for basic representation, or a proper class.
        // Actually, let's create a quick data class for serialization just for the export.
        
        val jsonStr = json.encodeToString(
            kotlinx.serialization.json.JsonArray(
                jsonList.map { 
                    kotlinx.serialization.json.JsonObject(
                        mapOf(
                            "store" to kotlinx.serialization.json.JsonObject(
                                (it["store"] as Map<String, Any?>).mapValues { entry -> 
                                    when(val v = entry.value) {
                                        is String -> kotlinx.serialization.json.JsonPrimitive(v)
                                        is Int -> kotlinx.serialization.json.JsonPrimitive(v)
                                        is List<*> -> kotlinx.serialization.json.JsonArray((v as List<String>).map { s -> kotlinx.serialization.json.JsonPrimitive(s) })
                                        null -> kotlinx.serialization.json.JsonNull
                                        else -> kotlinx.serialization.json.JsonPrimitive(v.toString())
                                    }
                                }
                            ),
                            "contacts" to kotlinx.serialization.json.JsonArray(
                                (it["contacts"] as List<Map<String, String?>>).map { c ->
                                    kotlinx.serialization.json.JsonObject(
                                        mapOf(
                                            "name" to (c["name"]?.let { kotlinx.serialization.json.JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull),
                                            "phone" to (c["phone"]?.let { kotlinx.serialization.json.JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
                                        )
                                    )
                                }
                            )
                        )
                    )
                }
            )
        )
        
        file.writeText(jsonStr)
        return file
    }

    fun exportToPdf(context: Context, storeData: StoreWithContacts, customFileName: String? = null): File {
        val store = storeData.store
        val contacts = storeData.contacts
        
        val fileName = customFileName?.let { if (it.endsWith(".pdf")) it else "$it.pdf" } ?: "outfit_${store.shopName.replace(" ", "_")}_${getTimestamp()}.pdf"
        val file = File(getExportDir(context), fileName)
        val document = PdfDocument()
        
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        
        val brandColor = Color.parseColor("#F62440")
        
        val titlePaint = Paint().apply {
            color = brandColor
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subTitlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalPaint = android.text.TextPaint().apply {
            color = Color.DKGRAY
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val borderPaint = Paint().apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        
        canvas.drawRoundRect(20f, 20f, 575f, 822f, 16f, 16f, borderPaint)
        
        var y = 70f
        val x = 50f
        val maxWidth = 495
        
        fun drawWrappedText(text: String, paint: android.text.TextPaint) {
            val staticLayout = android.text.StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
                .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.2f)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(x, y)
            staticLayout.draw(canvas)
            canvas.restore()
            y += staticLayout.height + 16f
        }
        
        // Shop Name
        val titlePaintText = android.text.TextPaint(titlePaint)
        val titleLayout = android.text.StaticLayout.Builder.obtain(store.shopName, 0, store.shopName.length, titlePaintText, maxWidth)
            .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(x, y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 40f
        
        canvas.drawText("LOCATION INFO", x, y, subTitlePaint)
        y += 32f
        
        val loc = listOfNotNull(store.area?.takeIf { it.isNotBlank() }, store.city?.takeIf { it.isNotBlank() }).joinToString(", ")
        if (loc.isNotBlank()) drawWrappedText("Area/City: $loc", normalPaint)
        if (store.address.isNotBlank()) drawWrappedText("Address: ${store.address}", normalPaint)
        if (!store.gstin.isNullOrBlank()) drawWrappedText("GSTIN: ${store.gstin}", normalPaint)
        if (store.categories.isNotEmpty()) drawWrappedText("Categories: ${store.categories.joinToString(", ")}", normalPaint)
        
        y += 20f
        canvas.drawText("CONTACTS", x, y, subTitlePaint)
        y += 32f
        
        contacts.forEach { contact ->
            val nameStr = if (!contact.name.isNullOrBlank()) "${contact.name}: " else ""
            drawWrappedText("• $nameStr${contact.phone}", normalPaint)
        }
        
        if (!store.notes.isNullOrBlank()) {
            y += 20f
            canvas.drawText("NOTES", x, y, subTitlePaint)
            y += 32f
            drawWrappedText(store.notes, normalPaint)
        }
        
        document.finishPage(page)
        FileOutputStream(file).use { os -> document.writeTo(os) }
        document.close()
        
        return file
    }

    fun exportListToPdf(context: Context, stores: List<StoreWithContacts>, customFileName: String? = null): File {
        val fileName = customFileName?.let { if (it.endsWith(".pdf")) it else "$it.pdf" } ?: "outfit_list_export_${getTimestamp()}.pdf"
        val file = File(getExportDir(context), fileName)
        val document = PdfDocument()
        
        // A4 Landscape: 842 x 595
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(842, 595, pageNum).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        
        val titlePaint = Paint().apply {
            color = Color.parseColor("#F62440")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        
        val normalTextPaint = android.text.TextPaint(normalPaint)
        var y = 50f
        
        fun drawWrappedCell(text: String, x: Float, y: Float, width: Int): Float {
            val staticLayout = android.text.StaticLayout.Builder.obtain(text, 0, text.length, normalTextPaint, width)
                .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                .build()
            canvas.save()
            canvas.translate(x, y)
            staticLayout.draw(canvas)
            canvas.restore()
            return staticLayout.height.toFloat()
        }

        fun drawHeader() {
            y = 50f
            canvas.drawText("Outfit Customer Data", 30f, y, titlePaint)
            y += 40f
            canvas.drawText("Shop Name", 30f, y, headerPaint)
            canvas.drawText("Contacts", 190f, y, headerPaint)
            canvas.drawText("Address", 350f, y, headerPaint)
            canvas.drawText("Area", 550f, y, headerPaint)
            canvas.drawText("City", 670f, y, headerPaint)
            y += 15f
            canvas.drawLine(30f, y - 5f, 812f, y - 5f, headerPaint)
            y += 15f
        }
        
        drawHeader()
        
        stores.forEach { (store, contacts) ->
            val allContactsStr = contacts.joinToString("\n") { c -> (c.name?.let { "$it - " } ?: "") + c.phone }
            val address = store.address ?: ""
            val shopName = store.shopName
            val area = store.area ?: ""
            val city = store.city ?: ""
            
            val addrLayout = android.text.StaticLayout.Builder.obtain(address, 0, address.length, normalTextPaint, 190).build()
            val shopLayout = android.text.StaticLayout.Builder.obtain(shopName, 0, shopName.length, normalTextPaint, 150).build()
            val contactsLayout = android.text.StaticLayout.Builder.obtain(allContactsStr, 0, allContactsStr.length, normalTextPaint, 150).build()
            
            val rowHeight = maxOf(20f, maxOf(addrLayout.height.toFloat(), maxOf(shopLayout.height.toFloat(), contactsLayout.height.toFloat()))) + 5f
            
            if (y + rowHeight > 550f) {
                canvas.drawText("Page $pageNum", 400f, 575f, headerPaint)
                document.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(842, 595, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                drawHeader()
            }
            
            drawWrappedCell(shopName, 30f, y, 150)
            drawWrappedCell(allContactsStr, 190f, y, 150)
            drawWrappedCell(address, 350f, y, 190)
            drawWrappedCell(area, 550f, y, 110)
            drawWrappedCell(city, 670f, y, 110)
            
            y += rowHeight
        }
        
        canvas.drawText("Page $pageNum", 400f, 575f, headerPaint)
        
        document.finishPage(page)
        FileOutputStream(file).use { os -> document.writeTo(os) }
        document.close()
        
        return file
    }
}
