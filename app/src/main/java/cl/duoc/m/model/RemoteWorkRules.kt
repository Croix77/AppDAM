package cl.duoc.m.model

object RemoteWorkRules {
    val subjects = WorkRules.subjects

    fun validation(
        title: String,
        instructions: String,
        dueDate: String,
        etiqueta: String = ""
    ): Map<String, String> = buildMap {
        for ((field, error) in WorkRules.creation(title, instructions, dueDate)) {
            put(if (field == "due") "dueDate" else field, error)
        }
        labelError(etiqueta)?.let { put("etiqueta", it) }
    }

    fun labelError(value: String): String? =
        if (value.trim().length > 120) "La etiqueta no puede superar 120 caracteres" else null
}
