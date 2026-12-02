package app.sbandcode.android.engine

import java.io.IOException

class LocalConnectionError(cause: IOException) : IOException(cause.message, cause)
class ApiError(val code: Int, message: String) : Exception(message)
