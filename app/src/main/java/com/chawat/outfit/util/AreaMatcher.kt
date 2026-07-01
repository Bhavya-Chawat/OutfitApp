package com.chawat.outfit.util

object AreaMatcher {
    fun extractAreaIfBangalore(city: String?, ocrText: String): String? {
        val isBangalore = city?.lowercase()?.contains("bangalore") == true || 
                          city?.lowercase()?.contains("bengaluru") == true
                          
        if (!isBangalore) return null
        
        val normalizedOcr = ocrText.lowercase()
        
        for (area in Constants.BANGALORE_AREAS) {
            // Very simple fuzzy matching: just check if the OCR text contains the area name
            if (normalizedOcr.contains(area.lowercase())) {
                return area
            }
        }
        
        return null
    }
}
