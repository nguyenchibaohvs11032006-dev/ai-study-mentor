package com.example.myapplication.data.model

import org.json.JSONArray
import org.json.JSONObject

data class StructuredAnswer(
    val steps: List<String>,
    val formulasOrConcepts: List<String>,
    val finalAnswer: String,
    val commonMistakes: List<String>,
    val followUpQuestions: List<String>
) {
    fun toJson(): String {
        val obj = JSONObject()
        obj.put("steps", JSONArray(steps))
        obj.put("formulasOrConcepts", JSONArray(formulasOrConcepts))
        obj.put("finalAnswer", finalAnswer)
        obj.put("commonMistakes", JSONArray(commonMistakes))
        obj.put("followUpQuestions", JSONArray(followUpQuestions))
        return obj.toString()
    }

    companion object {
        fun fromJson(jsonStr: String): StructuredAnswer {
            return try {
                val obj = JSONObject(jsonStr)
                val stepsList = mutableListOf<String>()
                val stepsArr = obj.optJSONArray("steps")
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        stepsList.add(stepsArr.getString(i))
                    }
                }

                val formulasList = mutableListOf<String>()
                val formulasArr = obj.optJSONArray("formulasOrConcepts")
                if (formulasArr != null) {
                    for (i in 0 until formulasArr.length()) {
                        formulasList.add(formulasArr.getString(i))
                    }
                }

                val mistakesList = mutableListOf<String>()
                val mistakesArr = obj.optJSONArray("commonMistakes")
                if (mistakesArr != null) {
                    for (i in 0 until mistakesArr.length()) {
                        mistakesList.add(mistakesArr.getString(i))
                    }
                }

                val followUpsList = mutableListOf<String>()
                val followUpsArr = obj.optJSONArray("followUpQuestions")
                if (followUpsArr != null) {
                    for (i in 0 until followUpsArr.length()) {
                        followUpsList.add(followUpsArr.getString(i))
                    }
                }

                StructuredAnswer(
                    steps = stepsList,
                    formulasOrConcepts = formulasList,
                    finalAnswer = obj.optString("finalAnswer", ""),
                    commonMistakes = mistakesList,
                    followUpQuestions = followUpsList
                )
            } catch (e: Exception) {
                StructuredAnswer(
                    steps = listOf("Không thể phân tích đáp án."),
                    formulasOrConcepts = emptyList(),
                    finalAnswer = jsonStr,
                    commonMistakes = emptyList(),
                    followUpQuestions = emptyList()
                )
            }
        }
    }
}
