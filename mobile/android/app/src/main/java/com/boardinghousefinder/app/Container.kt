package com.boardinghousefinder.app

import android.content.Context
import com.boardinghousefinder.app.data.ApiClient
import com.boardinghousefinder.app.data.Repository
import com.boardinghousefinder.app.data.SessionStore
import com.boardinghousefinder.app.data.StaffRepository

/** Creates the shared objects once. MainActivity calls init() before any screen is drawn. */
object Container {
    lateinit var appContext: Context
        private set

    /** Set when the user taps a nearby-listing notification; the student screens open that listing. */
    val pendingListingId = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    lateinit var repository: Repository
        private set

    lateinit var staff: StaffRepository
        private set

    private var started = false

    fun init(context: Context) {
        if (started) return
        started = true
        appContext = context.applicationContext
        val api = ApiClient(SessionStore(context))
        repository = Repository(api)
        staff = StaffRepository(api)
    }
}
