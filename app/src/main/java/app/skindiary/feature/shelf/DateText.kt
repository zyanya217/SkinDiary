package app.skindiary.feature.shelf

import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")

fun LocalDate.toDisplayText(): String = format(formatter)
