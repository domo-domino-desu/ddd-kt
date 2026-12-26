package ddd.platform.file

fun isSafePathSegment(value: String): Boolean =
    value.isNotBlank() &&
        value != "." &&
        value != ".." &&
        '/' !in value &&
        '\\' !in value &&
        '\u0000' !in value

fun hasSafeRelativePath(directories: List<String>, fileName: String): Boolean =
    directories.all(::isSafePathSegment) && isSafePathSegment(fileName)
