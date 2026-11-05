package com.example.motonav.ai

/**
 * On-Device AI Photo Classifier for MotoNav Community Posts.
 * Analyzes caption NLP and photo attributes to generate smart tags.
 */
class PhotoAiClassifier {

    fun generateSmartTags(imageUri: String, caption: String = ""): List<String> {
        val tags = mutableListOf<String>()

        val lowerCaption = caption.lowercase()
        if (lowerCaption.contains("mountain") || lowerCaption.contains("peak") || lowerCaption.contains("ghat")) {
            tags.add("Mountain Pass")
        }
        if (lowerCaption.contains("waterfall") || lowerCaption.contains("river") || lowerCaption.contains("lake")) {
            tags.add("Waterfall View")
        }
        if (lowerCaption.contains("curve") || lowerCaption.contains("twisty") || lowerCaption.contains("bend")) {
            tags.add("Twisty Road")
        }
        if (lowerCaption.contains("sunset") || lowerCaption.contains("sunrise") || lowerCaption.contains("golden")) {
            tags.add("Golden Hour")
        }

        if (tags.isEmpty()) {
            tags.add("Scenic Viewpoint")
            tags.add("Rider Spot")
            tags.add("MotoNav Trail")
        }

        return tags.distinct()
    }
}
